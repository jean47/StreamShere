package com.streamshere.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.streamshere.app.billing.BundleSettings
import com.streamshere.app.billing.CreatorTier
import com.streamshere.app.billing.Grade
import com.streamshere.app.billing.InvoiceStatus
import com.streamshere.app.billing.Money
import com.streamshere.app.billing.SubscriptionStatus
import com.streamshere.app.data.BillingStore
import com.streamshere.app.ui.BillingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BillingStateTest {

    private val clock = 1_767_000_000_000

    private fun state(): BillingState =
        BillingState(
            BillingStore(ApplicationProvider.getApplicationContext<Context>()),
            now = { clock }
        )

    private fun enabledOffer(): BundleSettings =
        BundleSettings(enabled = true, discountEnabled = true)

    @Test
    fun subscribingRecordsASimulatedInvoiceWithoutPayment() {
        val billing = state()
        billing.subscribe("Alice", CreatorTier.FAN)

        val invoice = billing.invoices.single()
        assertEquals(InvoiceStatus.SIMULATED, invoice.status)
        assertEquals(Money(299), invoice.paid)
        assertEquals(Money.ZERO, invoice.discount)
        assertEquals(Money(254), invoice.creatorShare)
        assertTrue(invoice.isValid)
    }

    @Test
    fun aPremiumUserSeesTheDiscountAndTheSavings() {
        val billing = state()
        billing.updateSettings(enabledOffer(), "fondateur")
        billing.setGrade(Grade.PREMIUM, "fondateur")
        billing.subscribe("Alice", CreatorTier.FAN)

        assertEquals(Money(30), billing.monthlySavings)
        assertEquals(Money(299), billing.monthlyReferenceTotal)
        assertEquals(Money(269), billing.monthlyPayableTotal)
        assertEquals(Money(15), billing.platformNet)
        assertEquals(1, billing.discountedSubscriptions)
    }

    @Test
    fun aFreeUserPaysFullPriceEvenWithTheOfferOpen() {
        val billing = state()
        billing.updateSettings(enabledOffer(), "fondateur")
        billing.subscribe("Alice", CreatorTier.LEGEND)

        assertEquals(Money.ZERO, billing.monthlySavings)
        assertEquals(Money(999), billing.monthlyPayableTotal)
    }

    @Test
    fun cancellingOneSubscriptionKeepsTheOthers() {
        val billing = state()
        billing.subscribe("Alice", CreatorTier.FAN)
        billing.subscribe("Bob", CreatorTier.VIP)

        val alice = billing.activeSubscriptions.first { it.creatorId == "Alice" }
        billing.cancel(alice.id)

        assertEquals(1, billing.activeSubscriptions.size)
        assertEquals("Bob", billing.activeSubscriptions.single().creatorId)
        assertEquals(SubscriptionStatus.CANCELED, billing.subscriptions.first { it.id == alice.id }.status)
        assertEquals(Money(499), billing.monthlyPayableTotal)
    }

    @Test
    fun losingPremiumRemovesTheDiscountOnTheMonthlyTotal() {
        val billing = state()
        billing.updateSettings(enabledOffer(), "fondateur")
        billing.setGrade(Grade.PREMIUM, "fondateur")
        billing.subscribe("Alice", CreatorTier.VIP)
        assertEquals(Money(449), billing.monthlyPayableTotal)

        billing.setGrade(Grade.FREE, "fondateur")
        assertEquals(Money(499), billing.monthlyPayableTotal)
        assertEquals(Money.ZERO, billing.monthlySavings)
    }

    @Test
    fun closingTheOfferRemovesTheDiscountWithoutTouchingSubscriptions() {
        val billing = state()
        billing.updateSettings(enabledOffer(), "fondateur")
        billing.setGrade(Grade.PREMIUM, "fondateur")
        billing.subscribe("Alice", CreatorTier.FAN)

        billing.toggleDiscount("fondateur")

        assertEquals(Money.ZERO, billing.monthlySavings)
        assertEquals(Money(299), billing.monthlyPayableTotal)
        assertEquals(1, billing.activeSubscriptions.size)
    }

    @Test
    fun everyChangeIsAudited() {
        val billing = state()
        billing.setGrade(Grade.PREMIUM, "fondateur")
        billing.updateSettings(enabledOffer(), "fondateur")
        billing.setDiscountPercent(15, "fondateur")

        assertTrue(billing.audit.any { it.field == "grade" && it.after == "PREMIUM" })
        assertTrue(billing.audit.any { it.field == "enabled" && it.after == "true" })
        assertTrue(billing.audit.any { it.field == "discountPercent" && it.before == "10" && it.after == "15" })
    }

    @Test
    fun subscriptionsSurviveARestart() {
        state().subscribe("Alice", CreatorTier.VIP)

        val restarted = state()
        assertEquals(1, restarted.subscriptions.size)
        assertEquals("Alice", restarted.subscriptions.single().creatorId)
        assertEquals(CreatorTier.VIP, restarted.subscriptions.single().tier)
    }

    @Test
    fun discountPercentIsClampedToASaneRange() {
        val billing = state()
        billing.setDiscountPercent(90, "fondateur")
        assertEquals(50, billing.settings.discountPercent)
        billing.setDiscountPercent(-5, "fondateur")
        assertEquals(0, billing.settings.discountPercent)
    }

    @Test
    fun noSubscriptionIsCreatedWithoutACreatorName() {
        val billing = state()
        billing.subscribe("   ", CreatorTier.FAN)
        assertEquals("Créateur", billing.subscriptions.single().creatorId)
        assertFalse(billing.subscriptions.single().id.isBlank())
    }
}
