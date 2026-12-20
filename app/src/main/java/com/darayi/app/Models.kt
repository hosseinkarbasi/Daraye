package com.darayi.app

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.UUID

const val CATEGORY_GOLD = "طلا و سکه"
const val CATEGORY_CURRENCY = "ارز"
const val CATEGORY_STOCKS = "بورس ایران"
const val CATEGORY_CRYPTO = "رمزارز"
const val CATEGORY_OTHER = "سایر دارایی‌ها"

const val UNIT_TOMAN = "تومان"
const val UNIT_USD = "دلار"
const val STOCK_KEY_PREFIX = "TSETMC:"

val categories: List<String> = listOf(
    CATEGORY_GOLD,
    CATEGORY_CURRENCY,
    CATEGORY_STOCKS,
    CATEGORY_CRYPTO,
    CATEGORY_OTHER
)

val zero: BigDecimal = BigDecimal.ZERO

private fun usDecimalFormat(pattern: String): DecimalFormat =
    DecimalFormat(pattern, DecimalFormatSymbols(Locale.US))

fun persianDigits(text: String): String =
    buildString(text.length) {
        for (c in text) {
            when (c) {
                in '0'..'9' -> append(('۰'.code + (c - '0')).toChar())
                else -> append(c)
            }
        }
    }

fun toPersianNumber(formattedAscii: String): String =
    buildString(formattedAscii.length) {
        for (c in formattedAscii) {
            when (c) {
                in '0'..'9' -> append(('۰'.code + (c - '0')).toChar())
                ',' -> append('٬')
                '.' -> append('٫')
                else -> append(c)
            }
        }
    }
private val BIDI_AND_INVISIBLE_REGEX = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]")
private val WHITESPACE_REGEX = Regex("[\\s\\u00A0]+")

private fun normalizePersianText(s: String): String =
    s.replace('ي', 'ی')
        .replace('ى', 'ی')
        .replace('ك', 'ک')

private fun normalizeDigits(s: String): String =
    buildString(s.length) {
        for (c in s) {
            val digit = Character.digit(c, 10)
            if (digit >= 0) append(('0'.code + digit).toChar()) else append(c)
        }
    }

fun number(s: String): BigDecimal? {
    val cleaned = normalizeDigits(s)
        .replace(BIDI_AND_INVISIBLE_REGEX, "")
        .trim()
        .removeSuffix("%")
        .trim()
        .replace(",", "")
        .replace("٬", "")
        .replace('٫', '.')
        .replace('−', '-')
        .replace(WHITESPACE_REGEX, "")

    if (cleaned.isEmpty()) return null
    val parsed = cleaned.toBigDecimalOrNull() ?: return null
    // Guard against extreme scientific-notation exponents causing OOM in toPlainString()/setScale()
    if (parsed.scale() !in -30..30) return null
    return parsed
}

fun symbol(s: String): String =
    normalizeDigits(normalizePersianText(s))
        .replace(BIDI_AND_INVISIBLE_REGEX, "")
        .replace(WHITESPACE_REGEX, "")
        .uppercase(Locale.ROOT)

fun normalizeCategory(raw: String?): String {
    val normalized = raw?.let { normalizePersianText(it).trim() }.orEmpty()
    return categories.firstOrNull { it == normalized } ?: CATEGORY_OTHER
}

fun defaultMeasureFor(category: String): String = when (category) {
    CATEGORY_GOLD -> "گرم"
    CATEGORY_STOCKS -> "سهم"
    CATEGORY_CURRENCY -> "واحد"
    CATEGORY_CRYPTO -> "واحد"
    else -> "عدد"
}

fun format(n: BigDecimal): String =
    toPersianNumber(usDecimalFormat("#,##0.########").format(n))

fun money(n: BigDecimal): String =
    format(n.setScale(0, RoundingMode.HALF_UP))

fun usdAmount(n: BigDecimal): String {
    val absVal = n.abs()
    val scale = if (absVal > zero && absVal < BigDecimal.ONE) 4 else 2
    val pattern = if (scale == 4) "#,##0.####" else "#,##0.##"
    return toPersianNumber(usDecimalFormat(pattern).format(n.setScale(scale, RoundingMode.HALF_UP)))
}

fun formatPercent(n: BigDecimal, decimals: Int = 2, showPlus: Boolean = true): String {
    val rounded = n.setScale(decimals, RoundingMode.HALF_UP)
    val prefix = if (showPlus && rounded > zero) "+" else ""
    return "$prefix${format(rounded)}٪"
}

data class Holding(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val key: String,
    val qty: BigDecimal,
    val measure: String,
    val type: String,
    val manual: Boolean,
    val price: BigDecimal,
    val unit: String
)

data class Quote(
    val price: BigDecimal,
    val unit: String,
    val stamp: String,
    val change: BigDecimal? = null,
    val period: String = "روزانه",
    val sourceTime: Long = 0,
    val fetchedAt: Long = 0
)

fun stockQuoteKey(sym: String): String = "$STOCK_KEY_PREFIX${symbol(sym)}"

fun quoteFor(h: Holding, quotes: Map<String, Quote>): Quote? {
    if (h.manual) return Quote(h.price, h.unit, "قیمت دستی")
    val normalizedKey = symbol(h.key)
    if (normalizedKey.isEmpty()) return null
    if (h.type == CATEGORY_STOCKS) {
        return quotes[stockQuoteKey(normalizedKey)]
            ?: quotes[normalizedKey]
            ?: quotes[h.key]
    }
    return quotes[normalizedKey] ?: quotes[h.key]
}

fun activeUsdQuote(quotes: Map<String, Quote>): Quote? =
    quotes["USD"]?.takeIf { it.unit == UNIT_TOMAN && it.price > zero }

fun effectiveFx(quotes: Map<String, Quote>, manualFx: String): BigDecimal =
    activeUsdQuote(quotes)?.price
        ?: number(manualFx)?.takeIf { it > zero }
        ?: zero

fun tomanValue(h: Holding, q: Quote?, fx: BigDecimal): BigDecimal? {
    if (q == null || q.price <= zero || h.qty <= zero) return null
    return when (q.unit) {
        UNIT_TOMAN -> h.qty * q.price
        UNIT_USD -> if (fx > zero) h.qty * q.price * fx else null
        else -> null
    }
}

fun share(value: BigDecimal, total: BigDecimal): BigDecimal =
    if (total <= zero) zero
    else value.multiply(BigDecimal(100)).divide(total, 1, RoundingMode.HALF_UP)

data class Valued(
    val holding: Holding,
    val quote: Quote?,
    val toman: BigDecimal?
)

enum class HoldingSort(val label: String) {
    VALUE_DESC("بیشترین ارزش"),
    CHANGE_DESC("بیشترین رشد"),
    NAME_ASC("حروف الفبا")
}

fun valued(
    items: List<Holding>,
    quotes: Map<String, Quote>,
    fx: BigDecimal,
    sort: HoldingSort = HoldingSort.VALUE_DESC
): List<Valued> {
    val mapped = items.map { holding ->
        val quote = quoteFor(holding, quotes)
        Valued(holding, quote, tomanValue(holding, quote, fx))
    }
    val comparator = when (sort) {
        HoldingSort.VALUE_DESC ->
            compareByDescending<Valued> { it.toman != null }
                .thenByDescending { it.toman }
                .thenBy { it.holding.name }
        HoldingSort.CHANGE_DESC ->
            compareByDescending<Valued> { it.quote?.change != null }
                .thenByDescending { it.quote?.change }
                .thenByDescending { it.toman != null }
                .thenByDescending { it.toman }
                .thenBy { it.holding.name }
        HoldingSort.NAME_ASC ->
            compareBy<Valued> { it.holding.name }
                .thenByDescending { it.toman != null }
                .thenByDescending { it.toman }
    }
    return mapped.sortedWith(comparator)
}

fun portfolioDailyChange(rows: List<Valued>): BigDecimal? {
    var weightedSum = zero
    var weightTotal = zero
    for (row in rows) {
        val toman = row.toman ?: continue
        val change = row.quote?.change ?: continue
        if (toman <= zero) continue
        weightedSum = weightedSum.add(toman.multiply(change))
        weightTotal = weightTotal.add(toman)
    }
    if (weightTotal <= zero) return null
    return weightedSum.divide(weightTotal, 2, RoundingMode.HALF_UP)
}

internal fun JSONObject.optCleanString(key: String): String? {
    if (isNull(key)) return null
    val raw = optString(key, "").trim()
    return raw.ifEmpty { null }
}

private fun buildStamp(date: String?, time: String?): String =
    listOfNotNull(date?.trim()?.ifEmpty { null }, time?.trim()?.ifEmpty { null })
        .joinToString(" ")

private fun normalizeStoredUnit(raw: String?): String = when (raw?.let { normalizePersianText(it).trim() }) {
    UNIT_TOMAN -> UNIT_TOMAN
    UNIT_USD, "USD", "$" -> UNIT_USD
    else -> raw?.trim().orEmpty()
}

object LegacyCodec {
    fun holdings(raw: String): List<Holding> {
        val array = JSONArray(raw)
        val usedIds = HashSet<String>(array.length())
        return (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            val rawId = obj.optCleanString("id")
            val id = if (rawId != null && usedIds.add(rawId)) {
                rawId
            } else {
                var candidate = "legacy-$i"
                var suffix = 1
                while (!usedIds.add(candidate)) {
                    candidate = "legacy-$i-$suffix"
                    suffix++
                }
                candidate
            }

            val name = obj.optCleanString("name") ?: error("Missing holding name at index $i")
            val qtyRaw = obj.optCleanString("qty") ?: error("Missing quantity at index $i")
            val qty = number(qtyRaw)?.takeIf { it >= zero } ?: error("Invalid quantity at index $i")
            val measure = obj.optCleanString("measure") ?: "عدد"
            val type = normalizeCategory(obj.optCleanString("type"))
            val manual = obj.optBoolean("manual", false)
            val price = obj.optCleanString("price")?.let(::number)?.takeIf { it >= zero } ?: zero
            val unit = normalizeStoredUnit(obj.optCleanString("unit")).ifEmpty { UNIT_TOMAN }

            Holding(
                id = id,
                name = name,
                key = symbol(obj.optCleanString("key").orEmpty()),
                qty = qty,
                measure = measure,
                type = type,
                manual = manual,
                price = price,
                unit = unit
            )
        }
    }

    fun encode(items: List<Holding>): String = JSONArray().apply {
        items.forEach { h ->
            put(
                JSONObject()
                    .put("id", h.id)
                    .put("name", h.name)
                    .put("key", h.key)
                    .put("qty", h.qty.toPlainString())
                    .put("measure", h.measure)
                    .put("type", h.type)
                    .put("manual", h.manual)
                    .put("price", h.price.toPlainString())
                    .put("unit", h.unit)
            )
        }
    }.toString()

    fun quotes(raw: String): Map<String, Quote> {
        val root = JSONObject(raw)
        val result = LinkedHashMap<String, Quote>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val rawKey = keys.next()
            val obj = root.optJSONObject(rawKey) ?: continue
            val normalizedKey = if (rawKey.startsWith(STOCK_KEY_PREFIX)) {
                stockQuoteKey(rawKey.removePrefix(STOCK_KEY_PREFIX))
            } else {
                symbol(rawKey)
            }
            if (normalizedKey.isEmpty() || normalizedKey == STOCK_KEY_PREFIX) continue

            val price = obj.optCleanString("price")?.let(::number) ?: zero
            val unit = normalizeStoredUnit(obj.optCleanString("unit"))
            val stamp = obj.optCleanString("stamp").orEmpty()
            val change = obj.optCleanString("changePercent")?.let(::number)
            val period = obj.optCleanString("changePeriod") ?: "روزانه"
            val sourceTime = obj.optLong("sourceTime", 0L)
            val fetchedAt = obj.optLong("fetchedAt", 0L)

            result[normalizedKey] = Quote(
                price = price,
                unit = unit,
                stamp = stamp,
                change = change,
                period = period,
                sourceTime = sourceTime,
                fetchedAt = fetchedAt
            )
        }
        return result
    }

    fun encodeQuotes(quotes: Map<String, Quote>): String = JSONObject().apply {
        quotes.forEach { (key, q) ->
            val obj = JSONObject()
                .put("price", q.price.toPlainString())
                .put("unit", q.unit)
                .put("stamp", q.stamp)
                .put("changePeriod", q.period)
                .put("sourceTime", q.sourceTime)
                .put("fetchedAt", q.fetchedAt)
            if (q.change != null) {
                obj.put("changePercent", q.change.toPlainString())
            }
            put(key, obj)
        }
    }.toString()
}

object PriceParser {
    fun market(raw: String): Map<String, Quote> {
        val root = JSONObject(raw)
        val result = LinkedHashMap<String, Quote>()
        val now = System.currentTimeMillis()

        for (section in listOf("gold", "currency", "cryptocurrency")) {
            val array = root.optJSONArray(section) ?: continue
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val sym = item.optCleanString("symbol")?.let(::symbol)?.ifEmpty { null } ?: continue
                var price = item.optCleanString("price")?.let(::number) ?: continue
                val rawUnit = item.optCleanString("unit")?.let { normalizePersianText(it) } ?: continue
                val unit = when (rawUnit) {
                    "ریال" -> {
                        price = price.divide(BigDecimal.TEN)
                        UNIT_TOMAN
                    }
                    UNIT_TOMAN -> UNIT_TOMAN
                    UNIT_USD, "USD", "$" -> UNIT_USD
                    else -> continue
                }
                if (price <= zero) continue

                val stamp = buildStamp(item.optCleanString("date"), item.optCleanString("time"))
                val change = item.optCleanString("change_percent")?.let(::number)
                val period = if (section == "cryptocurrency") "۲۴ ساعت" else "روزانه"
                val sourceTime = item.optLong("time_unix", 0L)

                // Preserve currency Toman rate if a symbol (e.g. USD) already exists in currency section
                if (section == "cryptocurrency" && sym == "USD" && result.containsKey(sym)) continue

                result[sym] = Quote(
                    price = price,
                    unit = unit,
                    stamp = stamp,
                    change = change,
                    period = period,
                    sourceTime = sourceTime,
                    fetchedAt = now
                )
            }
        }
        require(result.isNotEmpty()) { "Empty market quotes response" }
        return result
    }

    fun stocks(raw: String): Map<String, Quote> {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Empty stock response" }
        val parsed = JSONTokener(trimmed).nextValue()
        val array = when (parsed) {
            is JSONArray -> parsed
            is JSONObject -> parsed.optJSONArray("data")
                ?: throw IllegalArgumentException("Missing data array in stock response")
            else -> throw IllegalArgumentException("Unexpected stock response root")
        }

        val result = LinkedHashMap<String, Quote>()
        val now = System.currentTimeMillis()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val sym = item.optCleanString("l18")?.let(::symbol)?.ifEmpty { null } ?: continue

            val lastTrade = item.optCleanString("pl")?.let(::number)?.takeIf { it > zero }
            val closing = item.optCleanString("pc")?.let(::number)?.takeIf { it > zero }
            val rialPrice = lastTrade ?: closing ?: continue
            val tomanPrice = rialPrice.divide(BigDecimal.TEN)
            if (tomanPrice <= zero) continue

            val stamp = buildStamp(
                item.optCleanString("date"),
                item.optCleanString("time")
            ).ifEmpty { "آخرین جلسه" }
            val change = if (lastTrade != null) {
                item.optCleanString("plp")?.let(::number)
            } else {
                item.optCleanString("pcp")?.let(::number)
            }

            result[sym] = Quote(
                price = tomanPrice,
                unit = UNIT_TOMAN,
                stamp = stamp,
                change = change,
                period = "آخرین جلسه",
                fetchedAt = now
            )
        }
        require(result.isNotEmpty()) { "Empty stock quotes response" }
        return result
    }
}
