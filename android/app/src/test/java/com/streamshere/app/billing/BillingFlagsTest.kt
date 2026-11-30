package com.streamshere.app.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingFlagsTest {

    @Test
    fun everyCommercialFlagIsClosedByDefault() {
        val flags = BillingFlags()
        assertFalse(flags.subscriptionEnabled)
        assertFalse(flags.premiumEnabled)
        assertFalse(flags.paymentEnabled)
        assertFalse(flags.creatorSubscriptionsEnabled)
        assertFalse(flags.creatorPayoutsEnabled)
        assertFalse(flags.bundleEnabled)
        assertFalse(flags.bundleDiscountEnabled)
        assertTrue(flags.allDisabled)
        assertTrue(flags.enabledFlags.isEmpty())
    }

    @Test
    fun theLockedConstantCannotBeOpenedAccidentally() {
        val locked = BillingFlags.LOCKED
        assertTrue(locked.allDisabled)
        assertEquals(BillingFlags(), locked)
    }

    @Test
    fun openingAFlagIsVisibleAndExplicit() {
        val flags = BillingFlags(paymentEnabled = true)
        assertFalse(flags.allDisabled)
        assertEquals(listOf("paymentEnabled"), flags.enabledFlags)
    }

    @Test
    fun theBundleSettingsAreClosedByDefaultToo() {
        val settings = BundleSettings.DEFAULT
        assertFalse(settings.enabled)
        assertFalse(settings.discountEnabled)
        assertFalse(settings.isActiveAt(now = Long.MAX_VALUE / 2))
    }
}
