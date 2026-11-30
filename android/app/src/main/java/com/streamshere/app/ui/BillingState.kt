package com.streamshere.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.streamshere.app.billing.AuditEntry
import com.streamshere.app.billing.AuditLog
import com.streamshere.app.billing.BundleSettings
import com.streamshere.app.billing.CreatorSubscription
import com.streamshere.app.billing.CreatorTier
import com.streamshere.app.billing.DiscountEngine
import com.streamshere.app.billing.Grade
import com.streamshere.app.billing.Invoice
import com.streamshere.app.billing.InvoiceStatus
import com.streamshere.app.billing.Money
import com.streamshere.app.billing.RevenueSplit
import com.streamshere.app.billing.SubscriptionService
import com.streamshere.app.billing.SubscriptionStatus
import com.streamshere.app.data.BillingStore

/**
 * État des abonnements pour l'interface. Aucun débit : les abonnements créés ici
 * sont des simulations locales, et les factures portent le statut SIMULATED.
 */
class BillingState(
    private val store: BillingStore,
    private val now: () -> Long = { System.currentTimeMillis() }
) {
    var grade by mutableStateOf(store.grade())
        private set
    var subscriptions by mutableStateOf(store.subscriptions())
        private set
    var invoices by mutableStateOf(store.invoices())
        private set
    var settings by mutableStateOf(store.settings())
        private set
    var audit by mutableStateOf(store.audit())
        private set

    val activeSubscriptions: List<CreatorSubscription>
        get() = subscriptions.filter { it.isActive }

    val monthlyReferenceTotal: Money
        get() = Money(activeSubscriptions.sumOf { it.tier.monthly.cents })

    val monthlyPayableTotal: Money
        get() = Money(activeSubscriptions.sumOf { it.priceFor(grade, settings, now()).cents })

    val monthlySavings: Money
        get() = monthlyReferenceTotal - monthlyPayableTotal

    val creatorRevenue: Money
        get() = Money(activeSubscriptions.sumOf { RevenueSplit.creatorShare(it.tier.monthly).cents })

    val platformNet: Money
        get() = Money(
            activeSubscriptions.sumOf { sub ->
                val fee = RevenueSplit.platformFee(sub.tier.monthly)
                (fee - DiscountEngine.discountFor(sub.tier, grade, settings, now())).cents
            }
        )

    val discountedSubscriptions: Int
        get() = activeSubscriptions.count { DiscountEngine.discountFor(it.tier, grade, settings, now()).isPositive }

    fun priceFor(tier: CreatorTier): Money =
        DiscountEngine.priceFor(tier, grade, settings, now())

    fun discountFor(tier: CreatorTier): Money =
        DiscountEngine.discountFor(tier, grade, settings, now())

    fun subscribe(creatorName: String, tier: CreatorTier): CreatorSubscription {
        val timestamp = now()
        val id = "sub-${timestamp}-${subscriptions.size + 1}"
        val subscription = CreatorSubscription(
            id = id,
            creatorId = creatorName.trim().ifBlank { "Créateur" },
            tier = tier,
            status = SubscriptionStatus.ACTIVE,
            startedAt = timestamp,
            nextRenewalAt = timestamp + SubscriptionService.MONTH_MS
        )
        val invoice = Invoice.forSubscription(
            id = "inv-${timestamp}-${invoices.size + 1}",
            subscription = subscription,
            grade = grade,
            settings = settings,
            now = timestamp,
            status = InvoiceStatus.SIMULATED
        )
        subscriptions = subscriptions + subscription
        invoices = invoices + invoice
        store.saveSubscriptions(subscriptions)
        store.saveInvoices(invoices)
        return subscription
    }

    fun cancel(subscriptionId: String) {
        subscriptions = subscriptions.map { sub ->
            if (sub.id == subscriptionId) SubscriptionService.cancel(sub) else sub
        }
        store.saveSubscriptions(subscriptions)
    }

    fun setGrade(newGrade: Grade, actor: String) {
        if (newGrade == grade) return
        audit = audit + AuditEntry(now(), actor, "grade", grade.name, newGrade.name)
        store.saveAudit(audit)
        grade = newGrade
        store.saveGrade(newGrade)
    }

    fun updateSettings(newSettings: BundleSettings, actor: String) {
        val entries = AuditLog.diff(actor, settings, newSettings, now())
        if (entries.isEmpty()) return
        audit = audit + entries
        store.saveAudit(audit)
        settings = newSettings
        store.saveSettings(newSettings)
    }

    fun toggleBundle(actor: String) {
        updateSettings(settings.copy(enabled = !settings.enabled), actor)
    }

    fun toggleDiscount(actor: String) {
        updateSettings(settings.copy(discountEnabled = !settings.discountEnabled), actor)
    }

    fun setDiscountPercent(percent: Long, actor: String) {
        updateSettings(settings.copy(discountPercent = percent.coerceIn(0, 50)), actor)
    }

    fun toggleGradeEligibility(target: Grade, actor: String) {
        val grades = if (target in settings.eligibleGrades) {
            settings.eligibleGrades - target
        } else {
            settings.eligibleGrades + target
        }
        updateSettings(settings.copy(eligibleGrades = grades), actor)
    }

    fun toggleTierEligibility(target: CreatorTier, actor: String) {
        val tiers = if (target in settings.eligibleTiers) {
            settings.eligibleTiers - target
        } else {
            settings.eligibleTiers + target
        }
        updateSettings(settings.copy(eligibleTiers = tiers), actor)
    }

    fun resetForTests() {
        subscriptions = emptyList()
        invoices = emptyList()
        store.saveSubscriptions(emptyList())
        store.saveInvoices(emptyList())
    }
}
