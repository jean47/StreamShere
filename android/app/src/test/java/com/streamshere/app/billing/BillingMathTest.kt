package com.streamshere.app.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingMathTest {

    @Test
    fun catalogMatchesTheSpecification() {
        assertEquals(Money(0), Grade.FREE.monthly)
        assertEquals(Money(599), Grade.PREMIUM.monthly)
        assertEquals(Money(5999), Grade.PREMIUM.yearly)
        assertEquals(Money(999), Grade.CREATOR.monthly)
        assertEquals(Money(9999), Grade.CREATOR.yearly)

        assertEquals(Money(299), CreatorTier.FAN.monthly)
        assertEquals(Money(499), CreatorTier.VIP.monthly)
        assertEquals(Money(999), CreatorTier.LEGEND.monthly)
    }

    @Test
    fun tenPercentDiscountIsRoundedToTheCent() {
        assertEquals(Money(30), Rounding.percentOf(Money(299), 10))
        assertEquals(Money(50), Rounding.percentOf(Money(499), 10))
        assertEquals(Money(100), Rounding.percentOf(Money(999), 10))
    }

    @Test
    fun premiumPricesMatchTheSpecificationTable() {
        val settings = BundleSettings(enabled = true, discountEnabled = true)
        assertEquals("2,69 €", DiscountEngine.priceFor(CreatorTier.FAN, Grade.PREMIUM, settings).formatFr())
        assertEquals("4,49 €", DiscountEngine.priceFor(CreatorTier.VIP, Grade.PREMIUM, settings).formatFr())
        assertEquals("8,99 €", DiscountEngine.priceFor(CreatorTier.LEGEND, Grade.PREMIUM, settings).formatFr())
    }

    @Test
    fun creatorShareAndPlatformFeeAlwaysSumToTheReferencePrice() {
        val expected = mapOf(
            CreatorTier.FAN to (Money(254) to Money(45)),
            CreatorTier.VIP to (Money(424) to Money(75)),
            CreatorTier.LEGEND to (Money(849) to Money(150))
        )
        expected.forEach { (tier, shares) ->
            val creator = RevenueSplit.creatorShare(tier.monthly)
            val platform = RevenueSplit.platformFee(tier.monthly)
            assertEquals(tier.label, shares.first, creator)
            assertEquals(tier.label, shares.second, platform)
            assertEquals(tier.label, tier.monthly, creator + platform)
        }
    }

    @Test
    fun platformNetIsCommissionMinusDiscountCost() {
        val settings = BundleSettings(enabled = true, discountEnabled = true)
        val fan = DiscountEngine.quote(listOf(CreatorSubSelection("c1", CreatorTier.FAN)), Grade.PREMIUM, settings)
        val line = fan.lines.single()
        assertEquals(Money(15), line.platformNet)
        assertEquals(Money(45), line.platformFee)
        assertEquals(Money(30), line.discountCost)
    }

    @Test
    fun moneyIsFormattedAndParsedInFrench() {
        assertEquals("2,69 €", Money(269).formatFr())
        assertEquals("59,99 €", Money(5999).formatFr())
        assertEquals("0,05 €", Money(5).formatFr())
        assertEquals(Money(269), Money.parse("2,69 €"))
        assertEquals(Money(269), Money.parse("2.69"))
        assertEquals(Money(5999), Money.parse(" 59,99 € "))
    }

    @Test
    fun roundingNeverUsesFloatingPointResidues() {
        var total = Money.ZERO
        repeat(100) { total += Rounding.percentOf(Money(299), 10) }
        assertEquals(Money(3000), total)
        assertTrue(total.cents == 3000L)
    }
}
