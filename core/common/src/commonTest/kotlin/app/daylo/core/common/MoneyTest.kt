package app.daylo.core.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MoneyTest {
    @Test
    fun poundsAndPiastersBecomeOneLong() {
        assertEquals(Money(1250), Money.pounds(12, 50))
        assertEquals(Money(-305), Money.pounds(-3, 5))
    }

    @Test
    fun mathHasNoRoundingDrift() {
        val tenTimesTenPiasters = List(10) { Money(10) }.sum()
        assertEquals(Money(100), tenTimesTenPiasters)
        assertEquals(Money(150), Money(100) + Money(50))
        assertEquals(Money(-50), Money(100) - Money(150))
        assertEquals(Money(600), Money(200) * 3)
    }

    @Test
    fun plainStringKeepsTwoDecimals() {
        assertEquals("12.50", Money(1250).toPlainString())
        assertEquals("0.05", Money(5).toPlainString())
        assertEquals("-3.05", Money(-305).toPlainString())
    }

    @Test
    fun comparesByValue() {
        assertTrue(Money(100) > Money(99))
        assertTrue(Money(-1).isNegative)
    }

    @Test
    fun rejectsPiastersOutOfRange() {
        assertFailsWith<IllegalArgumentException> { Money.pounds(1, 100) }
    }
}
