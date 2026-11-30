package com.streamshere.app.billing

enum class InvoiceStatus { PAID, FAILED, REFUNDED, PARTIALLY_REFUNDED, SIMULATED }

/**
 * Facture d'un abonnement créateur. Elle conserve séparément les huit montants
 * exigés au §6 : prix public, remise, montant payé, dû créateur, commission,
 * coût de la remise, frais et taxes.
 */
data class Invoice(
    val id: String,
    val subscriptionId: String,
    val creatorId: String,
    val tier: CreatorTier,
    val grade: Grade,
    val referencePrice: Money,
    val discount: Money,
    val paid: Money,
    val creatorShare: Money,
    val platformFee: Money,
    val discountCost: Money,
    val fees: Money = Money.ZERO,
    val taxes: Money = Money.ZERO,
    val status: InvoiceStatus = InvoiceStatus.PAID,
    val paidAt: Long = 0
) {
    val platformNet: Money get() = platformFee - discountCost
    val platformNetAfterFees: Money get() = platformNet - fees

    fun violations(): List<String> {
        val issues = mutableListOf<String>()
        if (paid != referencePrice - discount) issues += "montant payé ≠ prix de référence − remise"
        if (creatorShare + platformFee != referencePrice) issues += "répartition 85/15 incohérente"
        if (discountCost != discount) issues += "coût de la remise incohérent"
        if (platformNet != platformFee - discountCost) issues += "net plateforme incohérent"
        return issues
    }

    val isValid: Boolean get() = violations().isEmpty()

    companion object {
        fun forSubscription(
            id: String,
            subscription: CreatorSubscription,
            grade: Grade,
            settings: BundleSettings,
            now: Long,
            fees: Money = Money.ZERO,
            status: InvoiceStatus = InvoiceStatus.PAID
        ): Invoice {
            val reference = subscription.tier.monthly
            val discount = DiscountEngine.discountFor(subscription.tier, grade, settings, now)
            val creatorShare = RevenueSplit.creatorShare(reference)
            return Invoice(
                id = id,
                subscriptionId = subscription.id,
                creatorId = subscription.creatorId,
                tier = subscription.tier,
                grade = grade,
                referencePrice = reference,
                discount = discount,
                paid = reference - discount,
                creatorShare = creatorShare,
                platformFee = reference - creatorShare,
                discountCost = discount,
                fees = fees,
                taxes = Money.ZERO,
                status = status,
                paidAt = now
            )
        }
    }
}
