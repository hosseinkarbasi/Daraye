package com.darayi.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.util.concurrent.atomic.AtomicLong

data class UiMessage(
    val id: Long,
    val text: String
)

class PortfolioViewModel(app: Application) : AndroidViewModel(app) {
    private val storage: PortfolioStorage = SharedPrefsPortfolioStorage(app)
    private val fetcher: PriceFetcher = BrsApiPriceFetcher()
    private val storageMutex = Mutex()
    private val messageCounter = AtomicLong(0L)
    private var inMemoryStocks: Map<String, Quote> = emptyMap()

    var holdings by mutableStateOf<List<Holding>>(emptyList())
        private set
    var quotes by mutableStateOf<Map<String, Quote>>(emptyMap())
        private set
    var apiKey by mutableStateOf("")
        private set
    var manualFx by mutableStateOf("")
        private set
    var hideBalances by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var initialized by mutableStateOf(false)
        private set
    var loadFailed by mutableStateOf(false)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var uiMessage by mutableStateOf<UiMessage?>(null)
        private set

    val fx: BigDecimal
        get() = effectiveFx(quotes, manualFx)

    init {
        loadFromStorage()
    }

    private fun postMessage(text: String) {
        uiMessage = UiMessage(messageCounter.incrementAndGet(), text)
    }

    fun consumeMessage(id: Long) {
        if (uiMessage?.id == id) {
            uiMessage = null
        }
    }

    fun retryLoad() {
        loadFromStorage()
    }

    private fun loadFromStorage() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val savedKey = storage.readApiKey()
                val savedFx = storage.readManualFx()
                val savedHide = storage.readHideBalances()
                val startupErrors = mutableListOf<String>()

                var failedHoldings = false
                var holdingsErrorText: String? = null
                val parsedHoldings = try {
                    LegacyCodec.holdings(storage.readHoldingsRaw())
                } catch (_: Exception) {
                    failedHoldings = true
                    holdingsErrorText =
                        "خواندن دارایی‌های قبلی ناموفق بود؛ اطلاعات قبلی حفظ شده و ذخیرهٔ جدید برای جلوگیری از حذف داده متوقف است."
                    startupErrors += holdingsErrorText
                    emptyList()
                }

                val parsedQuotes = try {
                    LegacyCodec.quotes(storage.readQuotesRaw())
                } catch (_: Exception) {
                    startupErrors += "قیمت‌های ذخیره‌شده خوانده نشد؛ دوباره قیمت‌ها را دریافت کن."
                    emptyMap()
                }

                InitialLoad(
                    holdings = parsedHoldings,
                    quotes = parsedQuotes,
                    apiKey = savedKey,
                    manualFx = savedFx,
                    hideBalances = savedHide,
                    loadFailed = failedHoldings,
                    loadError = holdingsErrorText,
                    messages = startupErrors
                )
            }

            holdings = loaded.holdings
            quotes = loaded.quotes
            apiKey = loaded.apiKey
            manualFx = loaded.manualFx
            hideBalances = loaded.hideBalances
            loadFailed = loaded.loadFailed
            loadError = loaded.loadError
            initialized = true
            if (loaded.messages.isNotEmpty()) {
                postMessage(loaded.messages.joinToString("\n"))
            }
        }
    }

    private fun persistStateAsync(
        holdingsToSave: List<Holding>? = null,
        quotesToSave: Map<String, Quote>? = null
    ) {
        viewModelScope.launch {
            storageMutex.withLock {
                withContext(Dispatchers.IO) {
                    holdingsToSave?.let { storage.writeHoldingsRaw(LegacyCodec.encode(it)) }
                    quotesToSave?.let { storage.writeQuotesRaw(LegacyCodec.encodeQuotes(it)) }
                }
            }
        }
    }

    fun resetCorruptedHoldings() {
        if (!loadFailed) return
        holdings = emptyList()
        loadFailed = false
        loadError = null
        persistStateAsync(holdingsToSave = emptyList())
        postMessage("فهرست دارایی‌ها بازنشانی شد؛ حالا می‌توانی دارایی جدید ثبت کنی.")
    }

    fun save(h: Holding) {
        if (loadFailed) return
        val updatedHoldings = if (holdings.any { it.id == h.id }) {
            holdings.map { if (it.id == h.id) h else it }
        } else {
            holdings + h
        }
        holdings = updatedHoldings

        var quotesChanged = false
        var updatedQuotes = quotes
        if (!h.manual && h.type == CATEGORY_STOCKS) {
            val cachedStockQuote = inMemoryStocks[symbol(h.key)]
            if (cachedStockQuote != null) {
                updatedQuotes = LinkedHashMap(updatedQuotes).apply {
                    put(stockQuoteKey(h.key), cachedStockQuote)
                }
                quotes = updatedQuotes
                quotesChanged = true
            }
        }

        val prunedQuotes = pruneQuotesForStorage(updatedQuotes, updatedHoldings)
        if (prunedQuotes.size != updatedQuotes.size) {
            quotes = prunedQuotes
            quotesChanged = true
        }

        persistStateAsync(
            holdingsToSave = updatedHoldings,
            quotesToSave = if (quotesChanged) prunedQuotes else null
        )
    }

    fun remove(h: Holding) {
        if (loadFailed) return
        val updatedHoldings = holdings.filterNot { it.id == h.id }
        holdings = updatedHoldings
        val prunedQuotes = pruneQuotesForStorage(quotes, updatedHoldings)
        val quotesChanged = prunedQuotes.size != quotes.size
        if (quotesChanged) {
            quotes = prunedQuotes
        }
        persistStateAsync(
            holdingsToSave = updatedHoldings,
            quotesToSave = if (quotesChanged) prunedQuotes else null
        )
    }

    fun toggleHideBalances() {
        val next = !hideBalances
        hideBalances = next
        viewModelScope.launch {
            storageMutex.withLock {
                withContext(Dispatchers.IO) {
                    storage.writeHideBalances(next)
                }
            }
        }
    }

    fun settings(key: String, fxRate: String) {
        val trimmedKey = key.trim()
        val trimmedFx = fxRate.trim()
        apiKey = trimmedKey
        manualFx = trimmedFx
        viewModelScope.launch {
            storageMutex.withLock {
                withContext(Dispatchers.IO) {
                    storage.writeApiKey(trimmedKey)
                    storage.writeManualFx(trimmedFx)
                }
            }
        }
    }

    fun clearCachedQuotes() {
        quotes = emptyMap()
        inMemoryStocks = emptyMap()
        persistStateAsync(quotesToSave = emptyMap())
        postMessage("کش قیمت‌ها پاک شد.")
    }

    fun refresh() {
        if (busy) return
        if (apiKey.isBlank()) {
            postMessage("کلید منبع قیمت را در تنظیمات وارد کن.")
            return
        }
        busy = true
        val currentKey = apiKey
        val snapshotHoldings = holdings
        val snapshotQuotes = quotes
        val snapshotStockCache = inMemoryStocks

        viewModelScope.launch {
            try {
                val result = refreshPrices(
                    apiKey = currentKey,
                    holdings = snapshotHoldings,
                    existingQuotes = snapshotQuotes,
                    existingStockCache = snapshotStockCache,
                    fetcher = fetcher
                )
                inMemoryStocks = result.stockCache
                if (result.changed) {
                    // Reconcile against latest holdings in case user added/removed items mid-refresh
                    val latestHoldings = holdings
                    val reconciled = LinkedHashMap(result.quotes)
                    for (item in latestHoldings) {
                        if (!item.manual && item.type == CATEGORY_STOCKS) {
                            result.stockCache[symbol(item.key)]?.let { q ->
                                reconciled[stockQuoteKey(item.key)] = q
                            }
                        }
                    }
                    val finalQuotes = pruneQuotesForStorage(reconciled, latestHoldings)
                    quotes = finalQuotes
                    storageMutex.withLock {
                        withContext(Dispatchers.IO) {
                            storage.writeQuotesRaw(LegacyCodec.encodeQuotes(finalQuotes))
                        }
                    }
                }
                val feedback = if (result.errors.isEmpty()) {
                    "قیمت‌ها به‌روزرسانی شد؛ زمان هر قیمت روی کارت آن است."
                } else {
                    result.errors.joinToString("\n")
                }
                postMessage(feedback)
            } finally {
                busy = false
            }
        }
    }

    private data class InitialLoad(
        val holdings: List<Holding>,
        val quotes: Map<String, Quote>,
        val apiKey: String,
        val manualFx: String,
        val hideBalances: Boolean,
        val loadFailed: Boolean,
        val loadError: String?,
        val messages: List<String>
    )
}
