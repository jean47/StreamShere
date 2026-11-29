package com.streamshere.app.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionLifecycleTest {

    private val active = BundleSettings(enabled = true, discountEnabled = true)

    private fun subscription(
        id: String = "sub-1",
        tier: CreatorTier = CreatorTier.FAN,
        creatorId: String = "creator-1"
    ) = CreatorSubscription(id = id, creatorId = creatorId, tier = tier)

    @Test
    fun renewalAppliesThePremiumDiscount() {
        val result = SubscriptionService.renew(subscription(), Grade.PREMIUM, active, "inv-1", now = 10_000)
        assertNotNull(result.invoice)
        val invoice = result.invoice!!

        assertEquals(Money(299), invoice.referencePrice)
        assertEquals(Money(30), invoice.discount)
        assertEquals(Money(269), invoice.paid)
        assertEquals(Money(254), invoice.creatorShare)
        assertEquals(Money(45), invoice.platformFee)
        assertEquals(Money(15), invoice.platformNet)
        assertTrue(invoice.isValid)
        assertTrue(result.subscription.discountApplied)
        assertEquals(10_000 + SubscriptionService.MONTH_MS, result.subscription.nextRenewalAt)
    }

    @Test
    fun losingPremiumRemovesTheDiscountOnTheNextRenewal() {
        val result = SubscriptionService.renew(subscription(), Grade.FREE, active, "inv-2", now = 20_000)
        val invoice = result.invoice!!
        assertEquals(Money.ZERO, invoice.discount)
        assertEquals(Money(299), invoice.paid)
        assertEquals(Money(254), invoice.creatorShare)
        assertEquals(Money(45), invoice.platformFee)
        assertEquals(Money(45), invoice.platformNet)
    }

    @Test
    fun anAlreadyPaidInvoiceIsNeverRewritten() {
        val premiumInvoice = SubscriptionService.renew(subscription(), Grade.PREMIUM, active, "inv-3", now = 1).invoice!!
        val freeInvoice = SubscriptionService.renew(subscription(), Grade.FREE, active, "inv-4", now = 2).invoice!!

        assertEquals(Money(269), premiumInvoice.paid)
        assertEquals(Money(299), freeInvoice.paid)
        assertEquals(Money(30), premiumInvoice.discount)
        assertEquals(Money.ZERO, freeInvoice.discount)
    }

    @Test
    fun cancellingOneSubscriptionKeepsTheOthersActive() {
        val fan = subscription(id = "sub-fan")
        val vip = subscription(id = "sub-vip", tier = CreatorTier.VIP)

        val canceled = SubscriptionService.cancel(fan)

        assertEquals(SubscriptionStatus.CANCELED, canceled.status)
        assertEquals(SubscriptionStatus.ACTIVE, vip.status)
        assertEquals(Money(499), vip.referencePrice)
    }

    @Test
    fun aCanceledSubscriptionDoesNotRenew() {
        val canceled = SubscriptionService.cancel(subscription())
        val result = SubscriptionService.renew(canceled, Grade.PREMIUM, active, "inv-5", now = 3)
        assertNull(result.invoice)
        assertNotNull(result.reason)
    }

    @Test
    fun aFailedPaymentStopsTheRenewal() {
        val failed = SubscriptionService.markPaymentFailed(subscription())
        assertEquals(SubscriptionStatus.PAST_DUE, failed.status)

        val result = SubscriptionService.renew(failed, Grade.PREMIUM, active, "inv-6", now = 4)
        assertNull(result.invoice)
        assertEquals(SubscriptionStatus.PAST_DUE, result.subscription.status)
    }

    @Test
    fun aFullRefundRestoresTheContractualSplit() {
        val invoice = SubscriptionService.renew(subscription(), Grade.PREMIUM, active, "inv-7", now = 5).invoice!!
        val refund = SubscriptionService.refund(invoice, invoice.paid)

        assertEquals(Money(254), refund.creatorClawback)
        assertEquals(Money(15), refund.platformClawback)
        assertEquals(Money(30), refund.discountReversed)
        assertEquals(InvoiceStatus.REFUNDED, refund.invoice.status)
        assertEquals(invoice.paid, refund.creatorClawback + refund.platformClawback)
    }

    @Test
    fun aPartialRefundIsSplitToTheCent() {
        val invoice = SubscriptionService.renew(subscription(), Grade.PREMIUM, active, "inv-8", now = 6).invoice!!
        val refund = SubscriptionService.refund(invoice, Money(100))

        assertEquals(Money(94), refund.creatorClawback)
        assertEquals(Money(6), refund.platformClawback)
        assertEquals(Money(11), refund.discountReversed)
        assertEquals(Money(100), refund.creatorClawback + refund.platformClawback)
        assertEquals(InvoiceStatus.PARTIALLY_REFUNDED, refund.invoice.status)
    }

    @Test(expected = IllegalArgumentException::class)
    fun aRefundCannotExceedThePaidAmount() {
        val invoice = SubscriptionService.renew(subscription(), Grade.PREMIUM, active, "inv-9", now = 7).invoice!!
        SubscriptionService.refund(invoice, Money(1000))
    }

    @Test
    fun aRefundedInvoiceCannotBeRefundedTwice() {
        val invoice = SubscriptionService.renew(subscription(), Grade.PREMIUM, active, "inv-10", now = 8).invoice!!
        val refunded = SubscriptionService.refund(invoice, invoice.paid).invoice
        try {
            SubscriptionService.refund(refunded, Money(10))
            throw AssertionError("un remboursement intégral doit clore la facture")
        } catch (expected: IllegalArgumentException) {
            assertEquals(InvoiceStatus.REFUNDED, refunded.status)
        }
    }
}
