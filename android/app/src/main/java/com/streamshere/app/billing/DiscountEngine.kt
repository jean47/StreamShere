package com.streamshere.app.billing

data class CreatorSubSelection(val creatorId: String, val tier: CreatorTier)

data class BundleLine(
    val creatorId: String,
    val tier: CreatorTier,
    val reference: Money,
    val discount: Money,
    val payable: Money,
    val creatorShare: Money,
    val platformFee: Money,
    val discountCost: Money,
    val platformNet: Money
)

data class BundleQuote(
    val grade: Grade,
    val lines: List<BundleLine>,
    val normalTotal: Money,
    val payableTotal: Money,
    val savings: Money,
    val discountCost: Money,
    val platformNet: Money
) {
    fun violations(): List<String> {
        val issues = mutableListOf<String>()
        lines.forEach { line ->
            if (line.payable != line.reference - line.discount) {
                issues += "${line.creatorId} : prix payé ≠ prix de référence − remise"
            }
            if (line.creatorShare + line.platformFee != line.reference) {
                issues += "${line.creatorId} : répartition 85/15 incohérente"
            }
            if (line.platformNet != line.platformFee - line.discount) {
                issues += "${line.creatorId} : net plateforme incohérent"
            }
            if (line.discountCost != line.discount) {
                issues += "${line.creatorId} : coût de la remise incohérent"
            }
        }
        if (normalTotal != Money(lines.sumOf { it.reference.cents })) issues += "total normal incohérent"
        if (payableTotal != normalTotal - savings) issues += "total payé incohérent"
        if (savings != discountCost) issues += "économie affichée ≠ coût de remise"
        return issues
    }

    val isValid: Boolean get() = violations().isEmpty()
}

/**
 * Calcul de l'offre combinée. La remise porte sur l'abonnement créateur,
 * jamais sur le grade StreamSphere, et elle est financée par StreamSphere :
 * la rémunération du créateur reste calculée sur le prix de référence.
 */
object DiscountEngine {

    fun isEligible(grade: Grade, settings: BundleSettings, now: Long = 0): Boolean =
        grade.bundleEligible && settings.isActiveAt(now) && grade in settings.eligibleGrades

    fun discountFor(
        tier: CreatorTier,
        grade: Grade,
        settings: BundleSettings,
        now: Long = 0
    ): Money {
        if (!isEligible(grade, settings, now)) return Money.ZERO
        if (tier !in settings.eligibleTiers) return Money.ZERO
        return Rounding.percentOf(tier.monthly, settings.discountPercent)
    }

    fun priceFor(tier: CreatorTier, grade: Grade, settings: BundleSettings, now: Long = 0): Money =
        tier.monthly - discountFor(tier, grade, settings, now)

    fun quote(
        selections: List<CreatorSubSelection>,
        grade: Grade,
        settings: BundleSettings,
        now: Long = 0
    ): BundleQuote {
        var remaining = settings.maxDiscount
        val lines = selections.map { selection ->
            val reference = selection.tier.monthly
            val raw = discountFor(selection.tier, grade, settings, now)
            val discount = when {
                raw.isZero -> Money.ZERO
                remaining == null -> raw
                remaining!!.cents >= raw.cents -> raw
                else -> Money.ZERO
            }
            if (!discount.isZero && remaining != null) {
                remaining = Money(remaining!!.cents - discount.cents)
            }
            val creatorShare = RevenueSplit.creatorShare(reference)
            val platformFee = reference - creatorShare
            BundleLine(
                creatorId = selection.creatorId,
                tier = selection.tier,
                reference = reference,
                discount = discount,
                payable = reference - discount,
                creatorShare = creatorShare,
                platformFee = platformFee,
                discountCost = discount,
                platformNet = platformFee - discount
            )
        }
        val normalTotal = Money(lines.sumOf { it.reference.cents })
        val payableTotal = Money(lines.sumOf { it.payable.cents })
        val discountCost = Money(lines.sumOf { it.discount.cents })
        val platformNet = Money(lines.sumOf { it.platformNet.cents })
        return BundleQuote(
            grade = grade,
            lines = lines,
            normalTotal = normalTotal,
            payableTotal = payableTotal,
            savings = normalTotal - payableTotal,
            discountCost = discountCost,
            platformNet = platformNet
        )
    }
}
