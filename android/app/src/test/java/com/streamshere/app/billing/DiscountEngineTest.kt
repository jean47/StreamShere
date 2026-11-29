package com.streamshere.app.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscountEngineTest {

    private val active = BundleSettings(enabled = true, discountEnabled = true)

    @Test
    fun freeUserPaysTheNormalPrice() {
        val quote = DiscountEngine.quote(
            listOf(CreatorSubSelection("c1", CreatorTier.FAN)),
            Grade.FREE,
            active
        )
        assertEquals(Money(299), quote.payableTotal)
        assertEquals(Money.ZERO, quote.savings)
        assertFalse(quote.lines.single().discount.isPositive)
    }

    @Test
    fun premiumGetsTenPercentOnEveryEligibleSubscription() {
        val quote = DiscountEngine.quote(
            listOf(
                CreatorSubSelection("c1", CreatorTier.FAN),
                CreatorSubSelection("c2", CreatorTier.VIP),
                CreatorSubSelection("c3", CreatorTier.LEGEND)
            ),
            Grade.PREMIUM,
            active
        )
        assertEquals(Money(1797), quote.normalTotal)
        assertEquals(Money(1617), quote.payableTotal)
        assertEquals(Money(180), quote.savings)
        assertEquals(Money(180), quote.discountCost)
        assertTrue(quote.isValid)
    }

    @Test
    fun creatorGradeGetsTheSameDiscountAsPremium() {
        val premium = DiscountEngine.quote(listOf(CreatorSubSelection("c1", CreatorTier.VIP)), Grade.PREMIUM, active)
        val creator = DiscountEngine.quote(listOf(CreatorSubSelection("c1", CreatorTier.VIP)), Grade.CREATOR, active)
        assertEquals(premium.payableTotal, creator.payableTotal)
        assertEquals(Money(449), creator.payableTotal)
    }

    @Test
    fun combinedPurchaseMatchesTheSpecificationExample() {
        val quote = DiscountEngine.quote(
            listOf(CreatorSubSelection("ventilateur", CreatorTier.FAN)),
            Grade.PREMIUM,
            active
        )
        val normal = Grade.PREMIUM.monthly + quote.normalTotal
        val combined = Grade.PREMIUM.monthly + quote.payableTotal
        assertEquals(Money(898), normal)
        assertEquals(Money(868), combined)
        assertEquals(Money(30), quote.savings)
    }

    @Test
    fun premiumGradeItselfIsNeverDiscounted() {
        val quote = DiscountEngine.quote(emptyList(), Grade.PREMIUM, active)
        assertEquals(Money.ZERO, quote.normalTotal)
        assertEquals(Money.ZERO, quote.payableTotal)
        assertEquals(Money.ZERO, quote.savings)
        assertTrue(quote.lines.isEmpty())
    }

    @Test
    fun ineligibleTierKeepsTheNormalPrice() {
        val restricted = active.copy(eligibleTiers = setOf(CreatorTier.FAN))
        val quote = DiscountEngine.quote(
            listOf(
                CreatorSubSelection("c1", CreatorTier.FAN),
                CreatorSubSelection("c2", CreatorTier.VIP)
            ),
            Grade.PREMIUM,
            restricted
        )
        assertEquals(Money(30), quote.lines[0].discount)
        assertEquals(Money.ZERO, quote.lines[1].discount)
        assertEquals(Money(30), quote.savings)
    }

    @Test
    fun closedSettingsGiveNoDiscountAtAll() {
        val quote = DiscountEngine.quote(
            listOf(CreatorSubSelection("c1", CreatorTier.LEGEND)),
            Grade.PREMIUM,
            BundleSettings.DEFAULT
        )
        assertEquals(Money(999), quote.payableTotal)
        assertEquals(Money.ZERO, quote.savings)
    }

    @Test
    fun discountBudgetCapsTheTotalSavings() {
        val capped = active.copy(maxDiscount = Money(30))
        val quote = DiscountEngine.quote(
            listOf(
                CreatorSubSelection("c1", CreatorTier.FAN),
                CreatorSubSelection("c2", CreatorTier.VIP),
                CreatorSubSelection("c3", CreatorTier.LEGEND)
            ),
            Grade.PREMIUM,
            capped
        )
        assertEquals(Money(30), quote.discountCost)
        assertEquals(Money(30), quote.savings)
        assertEquals(Money(299 - 30), quote.lines[0].payable)
        assertEquals(Money(499), quote.lines[1].payable)
        assertEquals(Money(999), quote.lines[2].payable)
        assertTrue(quote.isValid)
    }

    @Test
    fun promotionWindowIsRespected() {
        val windowed = active.copy(startsAt = 1_000, endsAt = 2_000)
        val before = DiscountEngine.quote(listOf(CreatorSubSelection("c1", CreatorTier.FAN)), Grade.PREMIUM, windowed, now = 500)
        val during = DiscountEngine.quote(listOf(CreatorSubSelection("c1", CreatorTier.FAN)), Grade.PREMIUM, windowed, now = 1_500)
        val after = DiscountEngine.quote(listOf(CreatorSubSelection("c1", CreatorTier.FAN)), Grade.PREMIUM, windowed, now = 2_500)

        assertEquals(Money.ZERO, before.savings)
        assertEquals(Money(30), during.savings)
        assertEquals(Money.ZERO, after.savings)
    }

    @Test
    fun everyQuoteKeepsTheCentInvariants() {
        val settings = BundleSettings(enabled = true, discountEnabled = true, discountPercent = 10)
        val quotes = listOf(Grade.FREE, Grade.PREMIUM, Grade.CREATOR).flatMap { grade ->
            CreatorTier.entries.map { tier ->
                DiscountEngine.quote(listOf(CreatorSubSelection("c", tier)), grade, settings)
            }
        }
        quotes.forEach { quote ->
            assertEquals(quote.violations().toString(), true, quote.isValid)
        }
    }
}
