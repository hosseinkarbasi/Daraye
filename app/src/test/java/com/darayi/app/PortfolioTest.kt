package com.darayi.app

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.net.UnknownHostException
import java.util.Locale

class PortfolioTest {
    private fun n(s: String) = BigDecimal(s)

    private fun holding(
        id: String,
        qty: String,
        type: String = CATEGORY_CRYPTO,
        manual: Boolean = false,
        price: BigDecimal = zero,
        unit: String = UNIT_TOMAN
    ) = Holding(
        id = id,
        name = id,
        key = id,
        qty = n(qty),
        measure = "عدد",
        type = type,
        manual = manual,
        price = price,
        unit = unit
    )

    @Test
    fun oldHoldingsSurviveKotlinMigration() {
        val legacy = """[{"name":"رمپنا","key":"رمپنا","qty":"7835","measure":"سهم","type":"بورس ایران","manual":false,"price":"0","unit":"تومان"},{"name":"پس‌انداز","key":"","qty":"125.75","measure":"دلار","type":"سایر دارایی‌ها","manual":true,"price":"1","unit":"دلار"}]"""
        val items = LegacyCodec.holdings(legacy)
        assertEquals("legacy-0", items[0].id)
        assertEquals(n("7835"), items[0].qty)
        assertEquals("رمپنا", items[0].key)
        assertTrue(items[1].manual)
        assertEquals(items, LegacyCodec.holdings(LegacyCodec.encode(items)))
    }

    @Test
    fun legacyHoldingsHandleJsonNullsDuplicateIdsAndUnknownCategories() {
        val raw = """[
            {"id":null,"name":"سکه","key":null,"qty":2,"measure":null,"type":"نامعتبر","manual":true,"price":50000000,"unit":null},
            {"id":null,"name":"بیت‌کوین","key":"btc","qty":"0.5","measure":"BTC","type":"رمزارز","manual":false,"price":null,"unit":"تومان"},
            {"id":"dup","name":"اول","key":"USD","qty":"10","measure":"دلار","type":"ارز","manual":false,"price":"0","unit":"تومان"},
            {"id":"dup","name":"دوم","key":"EUR","qty":"10","measure":"یورو","type":"ارز","manual":false,"price":"0","unit":"تومان"}
        ]"""
        val items = LegacyCodec.holdings(raw)
        assertEquals(4, items.size)
        assertEquals(4, items.map { it.id }.toSet().size)
        assertTrue(items.none { it.id == "null" })
        assertEquals(CATEGORY_OTHER, items[0].type)
        assertEquals("", items[0].key)
        assertEquals("عدد", items[0].measure)
        assertEquals(UNIT_TOMAN, items[0].unit)
        assertEquals("BTC", items[1].key)
    }

    @Test
    fun mixedPortfolioSortedAndSixPercentShare() {
        val holdings = listOf(
            holding("missing", "1"),
            holding("BTC", "0.002"),
            holding("gold", "10", CATEGORY_GOLD),
            holding("stock", "20000", CATEGORY_STOCKS)
        )
        val quotes = mapOf(
            "BTC" to Quote(n("30000"), UNIT_USD, ""),
            "gold" to Quote(n("5000000"), UNIT_TOMAN, ""),
            "stock" to Quote(n("2200"), UNIT_TOMAN, "")
        )
        val rows = valued(holdings, quotes, n("100000"))
        assertEquals(listOf("gold", "stock", "BTC", "missing"), rows.map { it.holding.id })
        val total = rows.mapNotNull { it.toman }.fold(zero, BigDecimal::add)
        assertEquals(0, n("100000000").compareTo(total))
        assertEquals(0, n("6").compareTo(share(rows[2].toman!!, total)))
        assertNull(tomanValue(holdings[1], quotes["BTC"], zero))
        assertNull(rows.last().toman)
    }

    @Test
    fun tomanValueRejectsUnknownOrEmptyUnits() {
        val h = holding("X", "10")
        assertNull(tomanValue(h, Quote(n("1000"), "", ""), n("100000")))
        assertNull(tomanValue(h, Quote(n("1000"), "ریال", ""), n("100000")))
        assertNull(tomanValue(h, Quote(n("1000"), "EUR", ""), n("100000")))
        assertEquals(0, n("10000").compareTo(tomanValue(h, Quote(n("1000"), UNIT_TOMAN, ""), zero)))
    }

    @Test
    fun pricesNormalizeUnitsAndKeepMissingChangeUnknown() {
        val q = PriceParser.market(
            """{"gold":[{"symbol":"IR_GOLD_18K","price":12000005,"unit":"ریال"}],"cryptocurrency":[{"symbol":"BTC","price":"103959","unit":"دلار","change_percent":-2.34}]}"""
        )
        assertEquals(0, n("1200000.5").compareTo(q["IR_GOLD_18K"]!!.price))
        assertNull(q["IR_GOLD_18K"]!!.change)
        assertEquals("", q["IR_GOLD_18K"]!!.stamp)
        assertEquals(n("-2.34"), q["BTC"]!!.change)
        assertEquals("۲۴ ساعت", q["BTC"]!!.period)

        val shares = PriceParser.stocks("""[{"l18":"رمپنا","pl":22000,"plp":1.2,"time":"12:30"}]""")
        assertEquals(0, n("2200").compareTo(shares["رمپنا"]!!.price))
        assertEquals("آخرین جلسه", shares["رمپنا"]!!.period)
        assertEquals("12:30", shares["رمپنا"]!!.stamp)
    }

    @Test
    fun parsersSurviveSingleMalformedItemAndHandleWrapperObject() {
        val market = PriceParser.market(
            """{
                "gold": [
                    {"price": 10000, "unit": "ریال"},
                    {"symbol": null, "price": 10000, "unit": "ریال"},
                    {"symbol": "IR_GOLD_18K", "price": "50000000", "unit": "ريال", "date": null, "time": "14:00"}
                ],
                "currency": [
                    {"symbol": "USD", "price": 90000, "unit": "تومان", "date": "1405/01/01", "time": "10:00"}
                ],
                "cryptocurrency": [
                    {"symbol": "USD", "price": 1, "unit": "دلار"}
                ]
            }"""
        )
        assertEquals(2, market.size)
        assertEquals(0, n("5000000").compareTo(market["IR_GOLD_18K"]!!.price))
        assertEquals("14:00", market["IR_GOLD_18K"]!!.stamp)
        // Currency Toman USD must not be overwritten by crypto section
        assertEquals(UNIT_TOMAN, market["USD"]!!.unit)
        assertEquals(0, n("90000").compareTo(market["USD"]!!.price))

        val wrappedStocks = PriceParser.stocks(
            """{"data":[
                {"pl": 1000},
                {"l18": "اخزا۱۰۱", "pl": 0, "pc": 950000, "pcp": 0.45, "time": "12:15"}
            ]}"""
        )
        assertEquals(1, wrappedStocks.size)
        val bond = wrappedStocks[symbol("اخزا101")]
        assertNotNull(bond)
        assertEquals(0, n("95000").compareTo(bond!!.price))
        assertEquals(n("0.45"), bond.change)
    }

    @Test
    fun persianNumbersSymbolsAndSmallCryptoValues() {
        assertEquals(n("1234.5"), number("  ۱٬۲۳۴٫۵  "))
        assertEquals(n("-2.5"), number("−2.5%"))
        assertNull(number("1e9999999"))
        assertEquals("اخزا101", symbol(" اخزا۱۰۱ "))
        assertEquals("رمپنا", symbol("رمپنا‌ "))
        assertEquals(
            0,
            n("1.477").compareTo(
                tomanValue(
                    holding("SHIB", "1"),
                    Quote(n("0.00001477"), UNIT_USD, ""),
                    n("100000")
                )
            )
        )
    }

    @Test
    fun formattingUsesPersianDigitsAndIsLocaleIndependent() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("۱٬۲۳۴٬۵۶۷٫۵", format(n("1234567.5")))
            assertEquals("۱٬۲۳۴٬۵۶۸", money(n("1234567.5")))
            assertEquals("۱۲٫۳۵", usdAmount(n("12.346")))
            assertEquals("۰٫۰۰۱۵", usdAmount(n("0.001477")))
            assertEquals("+۲٫۳۵٪", formatPercent(n("2.346")))
            assertEquals("-۱٫۲٪", formatPercent(n("-1.2")))
            assertEquals("۱۴۰۵/۰۷/۱۳ ۱۲:۳۰", persianDigits("1405/07/13 12:30"))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun weightedPortfolioDailyChangeAndSorting() {
        val holdings = listOf(
            holding("طلا", "10", CATEGORY_GOLD),
            holding("رمپنا", "100", CATEGORY_STOCKS),
            holding("دستی", "1", CATEGORY_OTHER, manual = true, price = n("10000000"))
        )
        val quotes = mapOf(
            "طلا" to Quote(n("3000000"), UNIT_TOMAN, "", change = n("2.0")),
            "رمپنا" to Quote(n("100000"), UNIT_TOMAN, "", change = n("-4.0"))
        )
        // طلا = 30M (+2%), رمپنا = 10M (-4%), دستی = 10M (no change)
        // Weighted change = (30*2 + 10*(-4)) / 40 = +20 / 40 = +0.50%
        val rowsByValue = valued(holdings, quotes, zero, HoldingSort.VALUE_DESC)
        assertEquals(listOf("طلا", "دستی", "رمپنا"), rowsByValue.map { it.holding.id })
        val daily = portfolioDailyChange(rowsByValue)
        assertNotNull(daily)
        assertEquals(0, n("0.50").compareTo(daily))

        val rowsByChange = valued(holdings, quotes, zero, HoldingSort.CHANGE_DESC)
        assertEquals(listOf("طلا", "رمپنا", "دستی"), rowsByChange.map { it.holding.id })

        val rowsByName = valued(holdings, quotes, zero, HoldingSort.NAME_ASC)
        assertEquals(listOf("دستی", "رمپنا", "طلا"), rowsByName.map { it.holding.id })
    }

    @Test
    fun cachedQuotesRoundTripAndKeyNormalization() {
        val q = mapOf(
            "USD" to Quote(n("100000"), UNIT_TOMAN, "1405/07/13", n("1.2"), "روزانه", 100, 200)
        )
        assertEquals(q, LegacyCodec.quotes(LegacyCodec.encodeQuotes(q)))

        val legacyQuotes = LegacyCodec.quotes(
            """{"btc":{"price":"90000","unit":"دلار","stamp":null,"changePercent":null,"changePeriod":null},"bad":"not-an-object"}"""
        )
        assertEquals(1, legacyQuotes.size)
        val btc = legacyQuotes["BTC"]
        assertNotNull(btc)
        assertEquals("", btc!!.stamp)
        assertNull(btc.change)
        assertEquals("روزانه", btc.period)
    }

    @Test
    fun effectiveFxAndActiveUsdQuoteStayConsistent() {
        val invalidUsd = mapOf("USD" to Quote(zero, UNIT_TOMAN, "1405/01/01"))
        assertNull(activeUsdQuote(invalidUsd))
        assertEquals(0, n("85000").compareTo(effectiveFx(invalidUsd, "85000")))

        val wrongUnitUsd = mapOf("USD" to Quote(n("1"), UNIT_USD, "1405/01/01"))
        assertNull(activeUsdQuote(wrongUnitUsd))
        assertEquals(0, n("85000").compareTo(effectiveFx(wrongUnitUsd, "85000")))

        val validUsd = mapOf("USD" to Quote(n("92000"), UNIT_TOMAN, "1405/01/01"))
        assertNotNull(activeUsdQuote(validUsd))
        assertEquals(0, n("92000").compareTo(effectiveFx(validUsd, "85000")))
    }

    @Test
    fun stockQuotesAvoidCollisionsAndPruneUnusedSymbols() = runBlocking {
        val holdings = listOf(
            holding("رمپنا", "100", CATEGORY_STOCKS),
            holding("BTC", "1", CATEGORY_CRYPTO)
        )
        val fetcher = object : PriceFetcher {
            override suspend fun fetchMarket(apiKey: String) = mapOf(
                "USD" to Quote(n("90000"), UNIT_TOMAN, "12:00"),
                "BTC" to Quote(n("80000"), UNIT_USD, "12:00")
            )

            override suspend fun fetchStocks(apiKey: String) = mapOf(
                "رمپنا" to Quote(n("2200"), UNIT_TOMAN, "12:30"),
                "فولاد" to Quote(n("500"), UNIT_TOMAN, "12:30"),
                "BTC" to Quote(n("100"), UNIT_TOMAN, "12:30")
            )
        }

        val result = refreshPrices(
            apiKey = "test-key",
            holdings = holdings,
            existingQuotes = emptyMap(),
            existingStockCache = emptyMap(),
            fetcher = fetcher
        )

        assertTrue(result.changed)
        assertTrue(result.errors.isEmpty())
        // Persisted quotes keep only owned stock (رمپنا), NOT unused فولاد
        assertTrue(result.quotes.containsKey(stockQuoteKey("رمپنا")))
        assertFalse(result.quotes.containsKey(stockQuoteKey("فولاد")))
        // In-memory cache keeps all fetched stocks for instant reuse in session
        assertTrue(result.stockCache.containsKey("فولاد"))
        // BTC crypto quote is untouched
        assertEquals(UNIT_USD, quoteFor(holdings[1], result.quotes)!!.unit)
        assertEquals(0, n("2200").compareTo(quoteFor(holdings[0], result.quotes)!!.price))
    }

    @Test
    fun refreshDoesNotMarkChangedWhenAllFetchesFail() = runBlocking {
        val existing = mapOf("USD" to Quote(n("90000"), UNIT_TOMAN, "12:00"))
        val failingFetcher = object : PriceFetcher {
            override suspend fun fetchMarket(apiKey: String): Map<String, Quote> {
                throw UnknownHostException("offline")
            }

            override suspend fun fetchStocks(apiKey: String): Map<String, Quote> {
                throw HttpStatusException(401)
            }
        }

        val result = refreshPrices(
            apiKey = "bad-key",
            holdings = listOf(holding("رمپنا", "10", CATEGORY_STOCKS)),
            existingQuotes = existing,
            existingStockCache = emptyMap(),
            fetcher = failingFetcher
        )

        assertFalse(result.changed)
        assertEquals(existing, result.quotes)
        assertEquals(2, result.errors.size)
        assertTrue(result.errors[0].contains("اینترنت"))
        assertTrue(result.errors[1].contains("کلید API"))
    }

    @Test(expected = Exception::class)
    fun rejectedApiErrorIsNotAZeroPrice() {
        PriceParser.market("""{"error":"invalid key"}""")
    }

    @Test
    fun defaultMeasureMatchesCategory() {
        assertEquals("گرم", defaultMeasureFor(CATEGORY_GOLD))
        assertEquals("سهم", defaultMeasureFor(CATEGORY_STOCKS))
        assertNotEquals("گرم", defaultMeasureFor(CATEGORY_OTHER))
    }
}
