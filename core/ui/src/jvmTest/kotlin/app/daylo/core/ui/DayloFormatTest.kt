package app.daylo.core.ui

import app.daylo.core.common.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class DayloFormatTest {
    private val arabicIndicDigits = '٠'..'٩'

    @Test
    fun arabicAlwaysUsesArabicIndicDigits() {
        val text = DayloFormat.number(1250, "ar")
        assertTrue(text.all { it !in '0'..'9' }, "Expected no Western digits in '$text'")
        assertTrue(text.any { it in arabicIndicDigits }, "Expected Arabic-Indic digits in '$text'")
    }

    @Test
    fun englishUsesWesternDigits() {
        assertEquals("1,250", DayloFormat.number(1250, "en"))
    }

    @Test
    fun moneyIsEgyptianPounds() {
        val english = DayloFormat.money(Money(65000), "en")
        assertTrue("650.00" in english, "Got '$english'")
        assertTrue("EGP" in english || "E£" in english, "Expected the EGP currency in '$english'")
        val arabic = DayloFormat.money(Money(65000), "ar")
        assertFalse(arabic.any { it in '0'..'9' }, "Expected Arabic digits in '$arabic'")
    }

    @Test
    fun wholePoundsDropThePiasters() {
        assertFalse("." in DayloFormat.money(Money(1_984_600), "en", showPiasters = false))
    }

    @Test
    fun longDateNamesTheWeekday() {
        assertTrue("Thursday" in DayloFormat.longDate(LocalDate(2026, 12, 10), "en"))
    }

    @Test
    fun detectsRightToLeft() {
        assertTrue(isRtlLanguage("ar"))
        assertTrue(isRtlLanguage("ar-EG"))
        assertTrue(isRtlLanguage("ar_EG"))
        assertFalse(isRtlLanguage("en-US"))
    }
}
