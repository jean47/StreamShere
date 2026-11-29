package com.streamshere.app.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditLogTest {

    @Test
    fun changingTheDiscountRateLeavesATrace() {
        val before = BundleSettings(enabled = true, discountEnabled = true, discountPercent = 10)
        val after = before.copy(discountPercent = 20)

        val entries = AuditLog.diff("fondateur", before, after, at = 42)

        assertEquals(1, entries.size)
        val entry = entries.single()
        assertEquals("discountPercent", entry.field)
        assertEquals("10", entry.before)
        assertEquals("20", entry.after)
        assertEquals("fondateur", entry.actor)
        assertEquals(42, entry.at)
    }

    @Test
    fun enablingTheOfferIsAudited() {
        val entries = AuditLog.diff("fondateur", BundleSettings.DEFAULT, BundleSettings(enabled = true), at = 1)
        assertTrue(entries.any { it.field == "enabled" && it.before == "false" && it.after == "true" })
    }

    @Test
    fun noChangeProducesNoEntry() {
        val settings = BundleSettings(enabled = true, discountEnabled = true)
        assertTrue(AuditLog.diff("fondateur", settings, settings.copy(), at = 7).isEmpty())
    }

    @Test
    fun everyEditableFieldIsCovered() {
        val before = BundleSettings()
        val after = BundleSettings(
            enabled = true,
            discountEnabled = true,
            discountPercent = 15,
            eligibleGrades = setOf(Grade.CREATOR),
            eligibleTiers = setOf(CreatorTier.LEGEND),
            startsAt = 10,
            endsAt = 20,
            maxDiscount = Money(500)
        )
        val fields = AuditLog.diff("fondateur", before, after, at = 0).map { it.field }.toSet()
        assertEquals(
            setOf(
                "enabled", "discountEnabled", "discountPercent",
                "eligibleGrades", "eligibleTiers", "startsAt", "endsAt", "maxDiscount"
            ),
            fields
        )
    }
}
