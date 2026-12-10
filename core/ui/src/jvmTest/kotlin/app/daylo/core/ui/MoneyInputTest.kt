package app.daylo.core.ui

import app.daylo.core.common.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MoneyInputTest {
    @Test
    fun readsWhatPeopleType() {
        assertEquals(Money(1_200), MoneyInput.parse("12"))
        assertEquals(Money(1_250), MoneyInput.parse("12.5"))
        assertEquals(Money(1_205), MoneyInput.parse(" 12,05 "))
        assertEquals(Money(1_250), MoneyInput.parse("١٢٫٥"))
        assertEquals(Money(50), MoneyInput.parse(".5"))
        assertEquals(Money(1_200), MoneyInput.parse("12."))
        assertEquals(Money(99_999_999_999_999), MoneyInput.parse("999999999999.99"))
    }

    @Test
    fun refusesWhatIsNotAnAmount() {
        listOf("", "  ", ".", "abc", "-5", "1.234", "1.2.3", "12 50", "1234567890123").forEach {
            assertNull(MoneyInput.parse(it), "\"$it\" should not be an amount")
        }
    }

    @Test
    fun writesAmountsBackForEditing() {
        assertEquals("12", MoneyInput.text(Money(1_200), "en"))
        assertEquals("12.50", MoneyInput.text(Money(1_250), "en"))
        assertEquals("1234.05", MoneyInput.text(Money(123_405), "en"))
        assertEquals("١٢٫٥٠", MoneyInput.text(Money(1_250), "ar"))
    }

    @Test
    fun whatIsWrittenReadsBackTheSame() {
        listOf(0L, 5L, 1_250L, 123_405L, 99_999_999L).forEach { piasters ->
            listOf("en", "ar").forEach { language ->
                assertEquals(Money(piasters), MoneyInput.parse(MoneyInput.text(Money(piasters), language)))
            }
        }
    }
}
