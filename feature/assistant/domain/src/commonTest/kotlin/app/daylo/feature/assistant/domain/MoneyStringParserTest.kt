package app.daylo.feature.assistant.domain

import app.daylo.core.common.Money
import app.daylo.feature.assistant.domain.rules.MoneyStringParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MoneyStringParserTest {
    @Test
    fun parsesWesternAndArabicDecimalAmountsWithoutFloats() {
        assertEquals(Money(14_550), MoneyStringParser.parseEgp("145.50"))
        assertEquals(Money(14_550), MoneyStringParser.parseEgp("EGP 145.5"))
        assertEquals(Money(12_000), MoneyStringParser.parseEgp("120"))
        assertEquals(Money(125_075), MoneyStringParser.parseEgp("1,250.75"))
        assertEquals(Money(12_550), MoneyStringParser.parseEgp("١٢٥٫٥"))
        assertEquals(Money(9_900), MoneyStringParser.parseEgp("٩٩ ج.م"))
    }

    @Test
    fun rejectsZeroNegativeOrMissingAmounts() {
        assertNull(MoneyStringParser.parseEgp(null))
        assertNull(MoneyStringParser.parseEgp(""))
        assertNull(MoneyStringParser.parseEgp("0"))
        assertNull(MoneyStringParser.parseEgp("0.00"))
        assertNull(MoneyStringParser.parseEgp("-45.00"))
        assertNull(MoneyStringParser.parseEgp("coffee"))
    }
}
