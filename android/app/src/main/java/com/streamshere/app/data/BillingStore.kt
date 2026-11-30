package com.streamshere.app.data

import android.content.Context
import com.streamshere.app.billing.AuditEntry
import com.streamshere.app.billing.BundleSettings
import com.streamshere.app.billing.CreatorSubscription
import com.streamshere.app.billing.CreatorTier
import com.streamshere.app.billing.Grade
import com.streamshere.app.billing.Invoice
import com.streamshere.app.billing.InvoiceStatus
import com.streamshere.app.billing.Money
import com.streamshere.app.billing.SubscriptionStatus
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistance locale des abonnements. Toute lecture est défensive : une entrée
 * abîmée est ignorée, jamais une exception au démarrage (cf. correctif 0.4.1).
 */
class BillingStore(context: Context) {

    private val prefs = context.getSharedPreferences("streamshere_billing", Context.MODE_PRIVATE)

    fun grade(): Grade = runCatching {
        Grade.valueOf(prefs.getString(KEY_GRADE, Grade.FREE.name) ?: Grade.FREE.name)
    }.getOrDefault(Grade.FREE)

    fun saveGrade(grade: Grade) {
        prefs.edit().putString(KEY_GRADE, grade.name).apply()
    }

    fun subscriptions(): List<CreatorSubscription> =
        readArray(KEY_SUBSCRIPTIONS) { json ->
            CreatorSubscription(
                id = json.str("id"),
                creatorId = json.str("creatorId"),
                tier = tierOf(json.str("tier")),
                status = runCatching { SubscriptionStatus.valueOf(json.str("status")) }
                    .getOrDefault(SubscriptionStatus.ACTIVE),
                startedAt = json.optLong("startedAt"),
                nextRenewalAt = json.optLong("nextRenewalAt"),
                discountApplied = json.optBoolean("discountApplied")
            )
        }.filter { it.id.isNotBlank() }

    fun saveSubscriptions(items: List<CreatorSubscription>) {
        writeArray(KEY_SUBSCRIPTIONS, JSONArray().apply {
            items.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("creatorId", item.creatorId)
                    put("tier", item.tier.name)
                    put("status", item.status.name)
                    put("startedAt", item.startedAt)
                    put("nextRenewalAt", item.nextRenewalAt)
                    put("discountApplied", item.discountApplied)
                })
            }
        })
    }

    fun invoices(): List<Invoice> =
        readArray(KEY_INVOICES) { json ->
            Invoice(
                id = json.str("id"),
                subscriptionId = json.optString("subscriptionId"),
                creatorId = json.str("creatorId"),
                tier = tierOf(json.str("tier")),
                grade = runCatching { Grade.valueOf(json.str("grade")) }.getOrDefault(Grade.FREE),
                referencePrice = Money(json.optLong("referencePrice")),
                discount = Money(json.optLong("discount")),
                paid = Money(json.optLong("paid")),
                creatorShare = Money(json.optLong("creatorShare")),
                platformFee = Money(json.optLong("platformFee")),
                discountCost = Money(json.optLong("discountCost")),
                fees = Money(json.optLong("fees")),
                taxes = Money(json.optLong("taxes")),
                status = runCatching { InvoiceStatus.valueOf(json.str("status")) }
                    .getOrDefault(InvoiceStatus.SIMULATED),
                paidAt = json.optLong("paidAt")
            )
        }.filter { it.id.isNotBlank() }

    fun saveInvoices(items: List<Invoice>) {
        writeArray(KEY_INVOICES, JSONArray().apply {
            items.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("subscriptionId", item.subscriptionId)
                    put("creatorId", item.creatorId)
                    put("tier", item.tier.name)
                    put("grade", item.grade.name)
                    put("referencePrice", item.referencePrice.cents)
                    put("discount", item.discount.cents)
                    put("paid", item.paid.cents)
                    put("creatorShare", item.creatorShare.cents)
                    put("platformFee", item.platformFee.cents)
                    put("discountCost", item.discountCost.cents)
                    put("fees", item.fees.cents)
                    put("taxes", item.taxes.cents)
                    put("status", item.status.name)
                    put("paidAt", item.paidAt)
                })
            }
        })
    }

    fun settings(): BundleSettings = runCatching {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return@runCatching BundleSettings.DEFAULT
        val json = JSONObject(raw)
        BundleSettings(
            enabled = json.optBoolean("enabled"),
            discountEnabled = json.optBoolean("discountEnabled"),
            discountPercent = json.optLong("discountPercent", 10),
            eligibleGrades = names(json.optJSONArray("eligibleGrades"))
                .mapNotNull { name -> Grade.entries.firstOrNull { it.name == name } }
                .toSet()
                .ifEmpty { BundleSettings.DEFAULT.eligibleGrades },
            eligibleTiers = names(json.optJSONArray("eligibleTiers"))
                .mapNotNull { name -> CreatorTier.entries.firstOrNull { it.name == name } }
                .toSet()
                .ifEmpty { BundleSettings.DEFAULT.eligibleTiers },
            startsAt = if (json.has("startsAt") && !json.isNull("startsAt")) json.optLong("startsAt") else null,
            endsAt = if (json.has("endsAt") && !json.isNull("endsAt")) json.optLong("endsAt") else null,
            maxDiscount = if (json.has("maxDiscount") && !json.isNull("maxDiscount")) {
                Money(json.optLong("maxDiscount"))
            } else {
                null
            }
        )
    }.getOrDefault(BundleSettings.DEFAULT)

    fun saveSettings(settings: BundleSettings) {
        val json = JSONObject().apply {
            put("enabled", settings.enabled)
            put("discountEnabled", settings.discountEnabled)
            put("discountPercent", settings.discountPercent)
            put("eligibleGrades", JSONArray(settings.eligibleGrades.map { it.name }))
            put("eligibleTiers", JSONArray(settings.eligibleTiers.map { it.name }))
            put("startsAt", settings.startsAt ?: JSONObject.NULL)
            put("endsAt", settings.endsAt ?: JSONObject.NULL)
            put("maxDiscount", settings.maxDiscount?.cents ?: JSONObject.NULL)
        }
        prefs.edit().putString(KEY_SETTINGS, json.toString()).apply()
    }

    fun audit(): List<AuditEntry> =
        readArray(KEY_AUDIT) { json ->
            AuditEntry(
                at = json.optLong("at"),
                actor = json.str("actor"),
                field = json.str("field"),
                before = json.str("before"),
                after = json.str("after")
            )
        }.filter { it.field.isNotBlank() }

    fun saveAudit(items: List<AuditEntry>) {
        writeArray(KEY_AUDIT, JSONArray().apply {
            items.forEach { item ->
                put(JSONObject().apply {
                    put("at", item.at)
                    put("actor", item.actor)
                    put("field", item.field)
                    put("before", item.before)
                    put("after", item.after)
                })
            }
        })
    }

    private fun <T> readArray(key: String, parse: (JSONObject) -> T): List<T> {
        val raw = runCatching { prefs.getString(key, null) }.getOrNull() ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                runCatching { parse(item) }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    private fun writeArray(key: String, array: JSONArray) {
        prefs.edit().putString(key, array.toString()).apply()
    }

    /** `optString` renvoie la chaîne "null" sur une valeur JSON nulle : on l'évite. */
    private fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key)

    private fun names(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
    }

    private fun tierOf(name: String): CreatorTier =
        CreatorTier.entries.firstOrNull { it.name == name } ?: CreatorTier.FAN

    private companion object {
        const val KEY_GRADE = "grade"
        const val KEY_SUBSCRIPTIONS = "subscriptions"
        const val KEY_INVOICES = "invoices"
        const val KEY_SETTINGS = "bundle_settings"
        const val KEY_AUDIT = "audit"
    }
}
