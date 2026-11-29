package com.streamshere.app.billing

enum class SubscriptionStatus { ACTIVE, PAST_DUE, CANCELED, REFUNDED }

/**
 * Un abonnement créateur a son propre statut et son propre historique :
 * en résilier un ne touche jamais aux autres.
 */
data class CreatorSubscription(
    val id: String,
    val creatorId: String,
    val tier: CreatorTier,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val startedAt: Long = 0,
    val nextRenewalAt: Long = 0,
    val discountApplied: Boolean = false
) {
    val referencePrice: Money get() = tier.monthly
    val isActive: Boolean get() = status == SubscriptionStatus.ACTIVE

    fun priceFor(grade: Grade, settings: BundleSettings, now: Long = 0): Money =
        DiscountEngine.priceFor(tier, grade, settings, now)
}

data class RenewalResult(
    val subscription: CreatorSubscription,
    val invoice: Invoice?,
    val reason: String? = null
)

data class RefundResult(
    val creatorClawback: Money,
    val platformClawback: Money,
    val discountReversed: Money,
    val invoice: Invoice
)

object SubscriptionService {

    const val MONTH_MS = 30L * 24 * 60 * 60 * 1000

    fun renew(
        subscription: CreatorSubscription,
        grade: Grade,
        settings: BundleSettings,
        invoiceId: String,
        now: Long,
        fees: Money = Money.ZERO
    ): RenewalResult {
        if (!subscription.isActive) {
            return RenewalResult(subscription, null, "abonnement inactif (${subscription.status})")
        }
        val invoice = Invoice.forSubscription(invoiceId, subscription, grade, settings, now, fees)
        val renewed = subscription.copy(
            nextRenewalAt = now + MONTH_MS,
            discountApplied = invoice.discount.isPositive
        )
        return RenewalResult(renewed, invoice)
    }

    fun markPaymentFailed(subscription: CreatorSubscription): CreatorSubscription =
        subscription.copy(status = SubscriptionStatus.PAST_DUE)

    fun cancel(subscription: CreatorSubscription): CreatorSubscription =
        subscription.copy(status = SubscriptionStatus.CANCELED)

    /**
     * Remboursement partiel ou total. Le créateur est repris au prorata de sa
     * part, le reste revient à StreamSphere : la somme des deux égale le montant
     * remboursé, au centime près.
     */
    fun refund(invoice: Invoice, amount: Money): RefundResult {
        require(
            invoice.status == InvoiceStatus.PAID || invoice.status == InvoiceStatus.PARTIALLY_REFUNDED
        ) { "facture non remboursable (${invoice.status})" }
        require(amount.isPositive) { "montant de remboursement nul" }
        require(amount <= invoice.paid) { "remboursement supérieur au montant payé" }

        val creatorClawback = Rounding.proportional(invoice.creatorShare, amount, invoice.paid)
        val discountReversed = Rounding.proportional(invoice.discount, amount, invoice.paid)
        val status = if (amount == invoice.paid) InvoiceStatus.REFUNDED else InvoiceStatus.PARTIALLY_REFUNDED
        return RefundResult(
            creatorClawback = creatorClawback,
            platformClawback = amount - creatorClawback,
            discountReversed = discountReversed,
            invoice = invoice.copy(status = status)
        )
    }
}
