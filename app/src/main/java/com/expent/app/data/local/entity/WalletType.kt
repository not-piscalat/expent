package com.expent.app.data.local.entity

import kotlinx.serialization.Serializable

/**
 * The kind of money a wallet holds. [OWN] is the user's own money (the default
 * wallet, always present). [BANK] is a traditional bank account.
 * [ONLINE_WALLET] is GCash, Maya, or similar. [CASH] is physical cash on hand.
 * [ENVELOPE] is a budget envelope — money set aside for a purpose (house budget,
 * grocery budget, etc.) that isn't the user's personal spending money.
 */
@Serializable
enum class WalletType {
    OWN, BANK, ONLINE_WALLET, CASH, ENVELOPE
}
