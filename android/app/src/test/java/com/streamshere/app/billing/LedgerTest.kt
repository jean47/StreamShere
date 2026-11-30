package com.streamshere.app.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerTest {

    private fun entry(
        id: String,
        key: String,
        amount: Long,
        type: LedgerType = LedgerType.INVOICE_PAID,
        creator: String = "creator-1"
    ) = LedgerEntry(
        id = id,
        type = type,
        amount = Money(amount),
        idempotencyKey = key,
        reference = creator
    )

    @Test
    fun aReplayedWebhookIsCountedOnce() {
        val ledger = Ledger()
        assertTrue(ledger.append(entry("e1", "evt_123", 269)))
        assertFalse(ledger.append(entry("e2", "evt_123", 269)))

        assertEquals(1, ledger.all().size)
        assertEquals(Money(269), ledger.totalOf(LedgerType.INVOICE_PAID))
        assertEquals(1, ledger.countOf(LedgerType.INVOICE_PAID))
    }

    @Test
    fun totalsAreAggregatedPerType() {
        val ledger = Ledger()
        ledger.append(entry("e1", "evt_1", 269))
        ledger.append(entry("e2", "evt_2", 449))
        ledger.append(entry("e3", "evt_3", 30, LedgerType.DISCOUNT_GRANTED))

        assertEquals(Money(718), ledger.totalOf(LedgerType.INVOICE_PAID))
        assertEquals(Money(30), ledger.totalOf(LedgerType.DISCOUNT_GRANTED))
        assertEquals(Money.ZERO, ledger.totalOf(LedgerType.CREATOR_PAYOUT))
    }

    @Test
    fun creatorBalanceSubstractsRefunds() {
        val ledger = Ledger()
        ledger.append(entry("e1", "payout_1", 254, LedgerType.CREATOR_PAYOUT))
        ledger.append(entry("e2", "refund_1", 100, LedgerType.REFUND))

        assertEquals(Money(154), ledger.balanceFor("creator-1"))
        assertEquals(Money.ZERO, ledger.balanceFor("creator-2"))
    }

    @Test
    fun entriesStayAppendOnly() {
        val ledger = Ledger()
        ledger.append(entry("e1", "evt_1", 269))
        val snapshot = ledger.all()
        ledger.append(entry("e2", "evt_2", 30, LedgerType.DISCOUNT_GRANTED))

        assertEquals(1, snapshot.size)
        assertEquals(2, ledger.all().size)
    }
}
