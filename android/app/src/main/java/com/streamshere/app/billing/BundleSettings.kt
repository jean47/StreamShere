package com.streamshere.app.billing

/**
 * Paramètres de l'offre combinée, pilotés par le centre de contrôle du fondateur.
 * Tous les verrous sont fermés par défaut : rien ne s'active sans un geste explicite.
 */
data class BundleSettings(
    val enabled: Boolean = false,
    val discountEnabled: Boolean = false,
    val discountPercent: Long = 10,
    val eligibleGrades: Set<Grade> = setOf(Grade.PREMIUM, Grade.CREATOR),
    val eligibleTiers: Set<CreatorTier> = setOf(CreatorTier.FAN, CreatorTier.VIP, CreatorTier.LEGEND),
    val startsAt: Long? = null,
    val endsAt: Long? = null,
    val maxDiscount: Money? = null
) {
    fun isActiveAt(now: Long): Boolean =
        enabled && discountEnabled && discountPercent > 0 &&
            (startsAt == null || now >= startsAt) &&
            (endsAt == null || now <= endsAt)

    companion object {
        val DEFAULT = BundleSettings()
        val OFF = BundleSettings(enabled = false, discountEnabled = false)
    }
}

data class AuditEntry(
    val at: Long,
    val actor: String,
    val field: String,
    val before: String,
    val after: String
)

/** Journal d'audit : chaque paramètre modifié laisse une trace, rien n'est écrasé. */
object AuditLog {

    fun diff(actor: String, before: BundleSettings, after: BundleSettings, at: Long): List<AuditEntry> {
        val entries = mutableListOf<AuditEntry>()
        fun record(field: String, old: Any?, new: Any?) {
            if (old != new) entries += AuditEntry(at, actor, field, old.toString(), new.toString())
        }
        record("enabled", before.enabled, after.enabled)
        record("discountEnabled", before.discountEnabled, after.discountEnabled)
        record("discountPercent", before.discountPercent, after.discountPercent)
        record("eligibleGrades", before.eligibleGrades, after.eligibleGrades)
        record("eligibleTiers", before.eligibleTiers, after.eligibleTiers)
        record("startsAt", before.startsAt, after.startsAt)
        record("endsAt", before.endsAt, after.endsAt)
        record("maxDiscount", before.maxDiscount, after.maxDiscount)
        return entries
    }
}
