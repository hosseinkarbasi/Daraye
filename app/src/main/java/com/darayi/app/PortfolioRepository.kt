package com.darayi.app

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import javax.net.ssl.HttpsURLConnection

private const val MAX_RESPONSE_BYTES = 12_000_000
private const val NETWORK_TIMEOUT_MS = 18_000

class HttpStatusException(val statusCode: Int) : IOException("HTTP $statusCode")
class ResponseTooLargeException : IOException("Response exceeds $MAX_RESPONSE_BYTES bytes")

interface PriceFetcher {
    suspend fun fetchMarket(apiKey: String): Map<String, Quote>
    suspend fun fetchStocks(apiKey: String): Map<String, Quote>
}

interface PortfolioStorage {
    fun readHoldingsRaw(): String
    fun writeHoldingsRaw(raw: String)
    fun readQuotesRaw(): String
    fun writeQuotesRaw(raw: String)
    fun readApiKey(): String
    fun writeApiKey(key: String)
    fun readManualFx(): String
    fun writeManualFx(fx: String)
    fun readHideBalances(): Boolean
    fun writeHideBalances(hide: Boolean)
}

class SharedPrefsPortfolioStorage(context: Context) : PortfolioStorage {
    private val prefs = context.getSharedPreferences("portfolio", Context.MODE_PRIVATE)

    override fun readHoldingsRaw(): String = prefs.getString("holdings", "[]") ?: "[]"
    override fun writeHoldingsRaw(raw: String) {
        prefs.edit().putString("holdings", raw).apply()
    }

    override fun readQuotesRaw(): String = prefs.getString("quotes", "{}") ?: "{}"
    override fun writeQuotesRaw(raw: String) {
        prefs.edit().putString("quotes", raw).apply()
    }

    override fun readApiKey(): String = prefs.getString("apiKey", "") ?: ""
    override fun writeApiKey(key: String) {
        prefs.edit().putString("apiKey", key).apply()
    }

    override fun readManualFx(): String = prefs.getString("usd", "") ?: ""
    override fun writeManualFx(fx: String) {
        prefs.edit().putString("usd", fx).apply()
    }

    override fun readHideBalances(): Boolean = prefs.getBoolean("hideBalances", false)
    override fun writeHideBalances(hide: Boolean) {
        prefs.edit().putBoolean("hideBalances", hide).apply()
    }
}

class BrsApiPriceFetcher : PriceFetcher {
    override suspend fun fetchMarket(apiKey: String): Map<String, Quote> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(apiKey, "UTF-8")
            val body = httpGet("https://api.brsapi.ir/Market/Gold_Currency.php?key=$encoded")
            PriceParser.market(body)
        }

    override suspend fun fetchStocks(apiKey: String): Map<String, Quote> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(apiKey, "UTF-8")
            val body = httpGet("https://api.brsapi.ir/Tsetmc/AllSymbols.php?key=$encoded&type=1")
            PriceParser.stocks(body)
        }

    private fun httpGet(url: String): String {
        val connection = (URL(url).openConnection() as HttpsURLConnection).apply {
            connectTimeout = NETWORK_TIMEOUT_MS
            readTimeout = NETWORK_TIMEOUT_MS
            setRequestProperty("User-Agent", "Mozilla/5.0 Darayi/2.0")
        }
        return try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw HttpStatusException(code)
            }
            val declaredLength = connection.contentLengthLong
            if (declaredLength > MAX_RESPONSE_BYTES.toLong()) {
                throw ResponseTooLargeException()
            }
            connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (out.size() + read > MAX_RESPONSE_BYTES) {
                        throw ResponseTooLargeException()
                    }
                    out.write(buffer, 0, read)
                }
                out.toString("UTF-8")
            }
        } finally {
            connection.disconnect()
        }
    }
}

fun describeNetworkError(error: Throwable, contextLabel: String): String = when (error) {
    is HttpStatusException -> when (error.statusCode) {
        401, 403 -> "$contextLabel ناموفق بود: کلید API نامعتبر یا فاقد دسترسی است."
        429 -> "$contextLabel ناموفق بود: محدودیت تعداد درخواست سرور (429)؛ کمی بعد دوباره تلاش کن."
        in 500..599 -> "$contextLabel ناموفق بود: سرور منبع قیمت موقتاً در دسترس نیست (کد ${error.statusCode})."
        else -> "$contextLabel ناموفق بود (خطای HTTP ${error.statusCode})."
    }
    is UnknownHostException -> "$contextLabel ناموفق بود: اتصال اینترنت را بررسی کن."
    is SocketTimeoutException -> "$contextLabel ناموفق بود: پاسخ‌گویی سرور زمان‌بر شد؛ دوباره تلاش کن."
    is ResponseTooLargeException -> "$contextLabel ناموفق بود: حجم پاسخ سرور بیش از حد مجاز است."
    is JSONException, is IllegalArgumentException ->
        "$contextLabel ناموفق بود: پاسخ منبع قیمت نامعتبر است؛ کلید یا وضعیت سرویس را بررسی کن."
    else -> "$contextLabel ناموفق بود؛ اینترنت و کلید را بررسی کن."
}

fun pruneQuotesForStorage(
    quotes: Map<String, Quote>,
    holdings: List<Holding>
): Map<String, Quote> {
    val activeStockKeys = holdings
        .asSequence()
        .filter { it.type == CATEGORY_STOCKS && !it.manual }
        .map { stockQuoteKey(it.key) }
        .toSet()

    return quotes.filterKeys { key ->
        !key.startsWith(STOCK_KEY_PREFIX) || key in activeStockKeys
    }
}

data class RefreshResult(
    val quotes: Map<String, Quote>,
    val stockCache: Map<String, Quote>,
    val changed: Boolean,
    val errors: List<String>
)

private suspend fun <T> runCatchingNonCancellation(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

suspend fun refreshPrices(
    apiKey: String,
    holdings: List<Holding>,
    existingQuotes: Map<String, Quote>,
    existingStockCache: Map<String, Quote>,
    fetcher: PriceFetcher
): RefreshResult = coroutineScope {
    val needStocks = holdings.any { it.type == CATEGORY_STOCKS && !it.manual }

    val marketDeferred = async {
        runCatchingNonCancellation { fetcher.fetchMarket(apiKey) }
    }
    val stocksDeferred = if (needStocks) {
        async { runCatchingNonCancellation { fetcher.fetchStocks(apiKey) } }
    } else {
        null
    }

    val updated = LinkedHashMap(existingQuotes)
    var updatedStockCache = existingStockCache
    val errors = mutableListOf<String>()
    var changed = false

    marketDeferred.await().fold(
        onSuccess = { marketQuotes ->
            updated.putAll(marketQuotes)
            changed = true
        },
        onFailure = { error ->
            errors += describeNetworkError(error, "دریافت طلا، ارز و رمزارز")
        }
    )

    stocksDeferred?.await()?.fold(
        onSuccess = { stockQuotes ->
            updatedStockCache = stockQuotes
            val ownedStockSymbols = holdings
                .asSequence()
                .filter { it.type == CATEGORY_STOCKS && !it.manual }
                .map { symbol(it.key) }
                .toSet()
            for (sym in ownedStockSymbols) {
                stockQuotes[sym]?.let { quote ->
                    updated[stockQuoteKey(sym)] = quote
                }
            }
            changed = true
        },
        onFailure = { error ->
            errors += describeNetworkError(error, "دریافت قیمت بورس") + " قیمت قبلی حفظ شد."
        }
    )

    RefreshResult(
        quotes = pruneQuotesForStorage(updated, holdings),
        stockCache = updatedStockCache,
        changed = changed,
        errors = errors
    )
}
