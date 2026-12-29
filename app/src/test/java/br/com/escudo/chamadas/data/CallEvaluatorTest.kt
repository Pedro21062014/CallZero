package br.com.escudo.chamadas.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CallEvaluatorTest {

    private fun calAt(hour: Int, minute: Int = 0): Calendar =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }

    // --- Calls that MUST NOT be blocked (no false positives) ---

    @Test
    fun defaultConfig_allowsNormalBrazilianCall() {
        val cfg = EscudoConfig()
        val res = CallEvaluator.evaluate("11987654321", cfg, isContact = false)
        assertFalse(res.shouldBlock)
        assertEquals(RuleCategory.ALLOWED, res.category)
    }

    @Test
    fun protectionPaused_allowsEverything() {
        val cfg = EscudoConfig(
            protectionEnabled = false,
            blockUnknown = true,
            blockPrivateNumbers = true,
            blockAllInternational = true,
            blockedDdds = setOf("11")
        )
        assertFalse(CallEvaluator.evaluate("11987654321", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("+15550199", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate(null, cfg, isContact = false, isRestrictedOrPrivate = true).shouldBlock)
    }

    @Test
    fun dddFilter_doesNotBlockOtherDdds() {
        val cfg = EscudoConfig(blockedDdds = setOf("11", "41"))
        assertFalse(CallEvaluator.evaluate("21987654321", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("81999998888", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("+5531988887777", cfg, isContact = false).shouldBlock)
    }

    @Test
    fun blockAllInternational_doesNotBlockBrazilPlus55OrDdd55() {
        val cfg = EscudoConfig(blockAllInternational = true)
        assertFalse(CallEvaluator.evaluate("+55 11 98765-4321", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("005511987654321", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("55999991234", cfg, isContact = false).shouldBlock) // DDD 55 (RS)
    }

    @Test
    fun explicitPlusDdiInBlockedPrefixes_doesNotFalseMatchBrazilianDdd11() {
        val cfg = EscudoConfig(blockedPrefixes = setOf("+1"))
        assertTrue(CallEvaluator.evaluate("+1 555-0199", cfg, isContact = false).shouldBlock)
        assertTrue(CallEvaluator.evaluate("0015550199", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("11987654321", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("+5511987654321", cfg, isContact = false).shouldBlock)
    }

    @Test
    fun specificDdi_doesNotBlockOtherCountries() {
        val cfg = EscudoConfig(blockedDdis = setOf("1", "234"))
        assertTrue(CallEvaluator.evaluate("+1 555-0199", cfg, isContact = false).shouldBlock)
        assertTrue(CallEvaluator.evaluate("+2348012345678", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("+351912345678", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("+5511987654321", cfg, isContact = false).shouldBlock)
    }

    @Test
    fun emergencyNumbers_areNeverBlocked() {
        val cfg = EscudoConfig(
            blockUnknown = true,
            blockShortNumbers = true,
            shortNumberMaxDigits = 8,
            blockAllInternational = true,
            blockedPrefixes = setOf("1", "9", "19")
        )
        listOf("190", "192", "193", "199", "180", "181", "100", "911", "112").forEach { num ->
            val res = CallEvaluator.evaluate(num, cfg, isContact = false)
            assertFalse("Emergency $num must never be blocked", res.shouldBlock)
            assertEquals(RuleCategory.EMERGENCY, res.category)
        }
    }

    @Test
    fun savedContact_isProtectedEvenWhenDddAndUnknownBlocked() {
        val cfg = EscudoConfig(
            protectContactsAlways = true,
            blockUnknown = true,
            blockedDdds = setOf("11"),
            blockedPrefixes = setOf("119")
        )
        val res = CallEvaluator.evaluate("11987654321", cfg, isContact = true)
        assertFalse(res.shouldBlock)
        assertEquals(RuleCategory.CONTACT, res.category)
    }

    @Test
    fun whitelist_withPlus55MatchesNationalAndCarrierFormat() {
        val cfg = EscudoConfig(
            blockUnknown = true,
            blockedDdds = setOf("11"),
            whitelist = setOf("+55 11 98765-4321")
        )
        assertFalse(CallEvaluator.evaluate("11987654321", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("01511987654321", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("+5511987654321", cfg, isContact = false).shouldBlock)
        // Different number with same DDD must still be blocked
        assertTrue(CallEvaluator.evaluate("11999998888", cfg, isContact = false).shouldBlock)
    }

    @Test
    fun repeatedCalls_allowedWhenEnabledAndThresholdReached() {
        val cfg = EscudoConfig(
            blockUnknown = true,
            allowRepeatedCalls = true,
            repeatedCallCount = 2
        )
        assertTrue(CallEvaluator.evaluate("21988887777", cfg, isContact = false, recentCallCount = 1).shouldBlock)
        val res = CallEvaluator.evaluate("21988887777", cfg, isContact = false, recentCallCount = 2)
        assertFalse(res.shouldBlock)
        assertEquals(RuleCategory.REPEATED, res.category)
    }

    @Test
    fun quietHours_blocksOnlyInsideWindowAndOnlyNonContacts() {
        val cfg = EscudoConfig(
            scheduleEnabled = true,
            scheduleStartHour = 22,
            scheduleEndHour = 7
        )
        // Inside overnight window (23:30 and 06:15)
        assertTrue(CallEvaluator.evaluate("21988887777", cfg, isContact = false, nowCalendar = calAt(23, 30)).shouldBlock)
        assertTrue(CallEvaluator.evaluate("21988887777", cfg, isContact = false, nowCalendar = calAt(6, 15)).shouldBlock)
        // Saved contact inside overnight window -> ALLOWED
        assertFalse(CallEvaluator.evaluate("21988887777", cfg, isContact = true, nowCalendar = calAt(23, 30)).shouldBlock)
        // Outside window (14:00 and 07:00) -> ALLOWED
        assertFalse(CallEvaluator.evaluate("21988887777", cfg, isContact = false, nowCalendar = calAt(14, 0)).shouldBlock)
        assertFalse(CallEvaluator.evaluate("21988887777", cfg, isContact = false, nowCalendar = calAt(7, 0)).shouldBlock)
    }

    // --- Calls that MUST be blocked ---

    @Test
    fun dddFilter_blocksMatchingDddAcrossAllBrazilianFormats() {
        val cfg = EscudoConfig(blockedDdds = setOf("11"))
        assertTrue(CallEvaluator.evaluate("11987654321", cfg, isContact = false).shouldBlock)
        assertTrue(CallEvaluator.evaluate("(11) 98765-4321", cfg, isContact = false).shouldBlock)
        assertTrue(CallEvaluator.evaluate("011987654321", cfg, isContact = false).shouldBlock)
        assertTrue(CallEvaluator.evaluate("01511987654321", cfg, isContact = false).shouldBlock)
        assertTrue(CallEvaluator.evaluate("+5511987654321", cfg, isContact = false).shouldBlock)
        assertTrue(CallEvaluator.evaluate("005511987654321", cfg, isContact = false).shouldBlock)
    }

    @Test
    fun telemarketing0303And0800_rulesWork() {
        val cfg = EscudoConfig(block0303 = true, block0800And4004 = true)
        assertTrue(CallEvaluator.evaluate("03031234567", cfg, isContact = false).shouldBlock)
        assertTrue(CallEvaluator.evaluate("08007771234", cfg, isContact = false).shouldBlock)
        assertTrue(CallEvaluator.evaluate("40041234", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("2133334444", cfg, isContact = false).shouldBlock)
    }

    @Test
    fun wildcardPattern_blocksOnlyMatchingNumbers() {
        val cfg = EscudoConfig(blockedPrefixes = setOf("11999*"))
        assertTrue(CallEvaluator.evaluate("11999123456", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("11988123456", cfg, isContact = false).shouldBlock)
    }

    @Test
    fun privateNumbers_respectBlockPrivateToggle() {
        assertTrue(CallEvaluator.evaluate(null, EscudoConfig(blockPrivateNumbers = true), isContact = false, isRestrictedOrPrivate = true).shouldBlock)
        assertFalse(CallEvaluator.evaluate(null, EscudoConfig(blockPrivateNumbers = false), isContact = false, isRestrictedOrPrivate = true).shouldBlock)
        assertTrue(CallEvaluator.evaluate("Privado", EscudoConfig(blockPrivateNumbers = true), isContact = false).shouldBlock)
    }

    @Test
    fun blockShortNumbers_blocksShortButNotNormal() {
        val cfg = EscudoConfig(blockShortNumbers = true, shortNumberMaxDigits = 5)
        assertTrue(CallEvaluator.evaluate("4040", cfg, isContact = false).shouldBlock)
        assertFalse(CallEvaluator.evaluate("21987654321", cfg, isContact = false).shouldBlock)
    }
}
