package com.streamshere.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.streamshere.app.billing.AuditEntry
import com.streamshere.app.billing.BundleSettings
import com.streamshere.app.billing.CreatorSubscription
import com.streamshere.app.billing.CreatorTier
import com.streamshere.app.billing.Grade
import com.streamshere.app.billing.Invoice
import com.streamshere.app.billing.InvoiceStatus
import com.streamshere.app.billing.Money
import com.streamshere.app.billing.SubscriptionStatus
import com.streamshere.app.data.BillingStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BillingStoreTest {

    private fun store(): BillingStore =
        BillingStore(ApplicationProvider.getApplicationContext<Context>())

    private fun subscription() = CreatorSubscription(
        id = "sub-1",
        creatorId = "Alice",
        tier = CreatorTier.VIP,
        status = SubscriptionStatus.ACTIVE,
        startedAt = 1_000,
        nextRenewalAt = 2_000,
        discountApplied = true
    )

    private fun invoice() = Invoice(
        id = "inv-1",
        subscriptionId = "sub-1",
        creatorId = "Alice",
        tier = CreatorTier.VIP,
        grade = Grade.PREMIUM,
        referencePrice = Money(499),
        discount = Money(50),
        paid = Money(449),
        creatorShare = Money(424),
        platformFee = Money(75),
        discountCost = Money(50),
        status = InvoiceStatus.SIMULATED,
        paidAt = 1_500
    )

    @Test
    fun gradeSurvivesARestart() {
        store().saveGrade(Grade.PREMIUM)
        assertEquals(Grade.PREMIUM, store().grade())
    }

    @Test
    fun subscriptionsAndInvoicesRoundTrip() {
        store().saveSubscriptions(listOf(subscription()))
        store().saveInvoices(listOf(invoice()))

        val restored = store().subscriptions().single()
        assertEquals("Alice", restored.creatorId)
        assertEquals(CreatorTier.VIP, restored.tier)
        assertEquals(2_000, restored.nextRenewalAt)
        assertTrue(restored.discountApplied)

        val restoredInvoice = store().invoices().single()
        assertEquals(Money(449), restoredInvoice.paid)
        assertEquals(Money(50), restoredInvoice.discountCost)
        assertEquals(InvoiceStatus.SIMULATED, restoredInvoice.status)
        assertTrue(restoredInvoice.isValid)
    }

    @Test
    fun settingsAndAuditRoundTrip() {
        val settings = BundleSettings(
            enabled = true,
            discountEnabled = true,
            discountPercent = 15,
            eligibleGrades = setOf(Grade.CREATOR),
            eligibleTiers = setOf(CreatorTier.LEGEND),
            maxDiscount = Money(500)
        )
        store().saveSettings(settings)
        store().saveAudit(listOf(AuditEntry(10, "fondateur", "discountPercent", "10", "15")))

        val restored = store().settings()
        assertEquals(15, restored.discountPercent)
        assertEquals(setOf(Grade.CREATOR), restored.eligibleGrades)
        assertEquals(setOf(CreatorTier.LEGEND), restored.eligibleTiers)
        assertEquals(Money(500), restored.maxDiscount)

        val entry = store().audit().single()
        assertEquals("discountPercent", entry.field)
        assertEquals("10", entry.before)
        assertEquals("15", entry.after)
    }

    @Test
    fun corruptedPreferencesNeverThrow() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("streamshere_billing", Context.MODE_PRIVATE)
            .edit()
            .putString("subscriptions", "{pas un tableau")
            .putString("invoices", "n'importe quoi")
            .putString("bundle_settings", "42")
            .putString("audit", "[{\"field\":null}]")
            .putString("grade", "PLATINUM")
            .commit()

        val store = BillingStore(context)
        assertEquals(Grade.FREE, store.grade())
        assertTrue(store.subscriptions().isEmpty())
        assertTrue(store.invoices().isEmpty())
        assertEquals(BundleSettings.DEFAULT, store.settings())
        assertTrue(store.audit().isEmpty())
    }

    @Test
    fun unknownEnumsFallBackInsteadOfCrashing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("streamshere_billing", Context.MODE_PRIVATE)
            .edit()
            .putString(
                "subscriptions",
                """[{"id":"s1","creatorId":"Bob","tier":"ULTRA","status":"PAUSED","nextRenewalAt":5}]"""
            )
            .commit()

        val restored = BillingStore(context).subscriptions().single()
        assertEquals(CreatorTier.FAN, restored.tier)
        assertEquals(SubscriptionStatus.ACTIVE, restored.status)
    }
}
