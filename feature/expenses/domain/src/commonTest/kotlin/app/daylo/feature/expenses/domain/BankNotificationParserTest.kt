package app.daylo.feature.expenses.domain

import app.daylo.core.common.Money
import app.daylo.feature.expenses.domain.rules.BankNotificationParser
import app.daylo.feature.expenses.domain.rules.BuiltInCategories
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BankNotificationParserTest {
    @Test
    fun parsesCibPurchaseNotification() {
        val parsed = BankNotificationParser.parse(
            packageName = "com.cib.mobile",
            title = "CIB",
            text = "Your card ending 1234 was used for a purchase of EGP 115.50 at Starbucks on 24/12/2026.",
            timestampMillis = 1_766_580_000_000L,
        )
        assertNotNull(parsed)
        assertEquals("CIB", parsed.provider)
        assertEquals(Money(11_550), parsed.amount)
        assertEquals("Starbucks", parsed.merchant)
        assertEquals(BuiltInCategories.FOOD, parsed.suggestedCategoryKey)
    }

    @Test
    fun parsesInstaPayAndArabicDigits() {
        val parsed = BankNotificationParser.parse(
            packageName = "com.instapay.eg",
            title = "InstaPay",
            text = "تم تحويل مبلغ ١٨٥.٠٠ ج.م إلى Karam El Sham بنجاح",
            timestampMillis = 1_766_580_000_000L,
        )
        assertNotNull(parsed)
        assertEquals("InstaPay", parsed.provider)
        assertEquals(Money(18_500), parsed.amount)
    }

    @Test
    fun parsesTeldaNbeBanqueMisrQnbAndWallets() {
        val telda = BankNotificationParser.parse("com.telda", "Telda", "Paid 240 EGP at TotalEnergies", 1000L)
        assertEquals("Telda", telda?.provider)
        assertEquals(BuiltInCategories.TRANSPORT, telda?.suggestedCategoryKey)

        val nbe = BankNotificationParser.parse("com.nbe", "NBE", "Purchase of 650 LE at El Ezaby Pharmacy", 1000L)
        assertEquals("NBE", nbe?.provider)
        assertEquals(BuiltInCategories.HEALTH, nbe?.suggestedCategoryKey)

        val vf = BankNotificationParser.parse("com.vodafone", "Vodafone Cash", "تم خصم 120 ج.م لدفع فاتورة WE", 1000L)
        assertEquals("Vodafone Cash", vf?.provider)
        assertEquals(Money(12_000), vf?.amount)
        assertEquals(BuiltInCategories.BILLS, vf?.suggestedCategoryKey)

        val qnb = BankNotificationParser.parse("com.qnb", "QNB", "Debited EGP 1,250.00 at Carrefour", 1000L)
        assertEquals("QNB", qnb?.provider)
        assertEquals(Money(125_000), qnb?.amount)

        val bm = BankNotificationParser.parse("com.banquemisr", "Banque Misr", "تم خصم 300 جنيه شراء لدى Talabat", 1000L)
        assertEquals("Banque Misr", bm?.provider)
        assertEquals(Money(30_000), bm?.amount)
    }

    @Test
    fun dropsOtpsDeclinedAndIncomingDeposits() {
        assertNull(BankNotificationParser.parse("com.cib", "CIB", "Your OTP verification code for EGP 500 purchase is 482910", 1000L))
        assertNull(BankNotificationParser.parse("com.nbe", "NBE", "كود رمز التحقق لعملية شراء 200 ج.م هو 9921", 1000L))
        assertNull(BankNotificationParser.parse("com.cib", "CIB", "Purchase of EGP 900 declined: insufficient balance", 1000L))
        assertNull(BankNotificationParser.parse("com.instapay", "InstaPay", "You received EGP 2,500 from Ahmed", 1000L))
        assertNull(BankNotificationParser.parse("com.nbe", "NBE", "تم إيداع 10000 ج.م في حسابك", 1000L))
        assertNull(BankNotificationParser.parse("com.whatsapp", "WhatsApp", "Meet me at Starbucks for 115 EGP", 1000L))
    }

    @Test
    fun parsesPastedGenericAndBankSmsWhileDroppingOtps() {
        val generic = BankNotificationParser.parsePastedText(
            "Purchase of EGP 275.00 at Costa Coffee using card ending 4321.",
            1000L,
        )
        assertNotNull(generic)
        assertEquals("Card / Bank", generic.provider)
        assertEquals(Money(27_500), generic.amount)
        assertEquals("Costa Coffee", generic.merchant)
        assertEquals(BuiltInCategories.FOOD, generic.suggestedCategoryKey)

        val cib = BankNotificationParser.parsePastedText("CIB: Debited EGP 180 at Uber", 1000L)
        assertNotNull(cib)
        assertEquals("CIB", cib.provider)
        assertEquals(Money(18_000), cib.amount)
        assertEquals(BuiltInCategories.TRANSPORT, cib.suggestedCategoryKey)

        assertNull(BankNotificationParser.parsePastedText("Your OTP for EGP 500 is 123456", 1000L))
        assertNull(BankNotificationParser.parsePastedText("Salary credited EGP 15,000", 1000L))
    }
}
