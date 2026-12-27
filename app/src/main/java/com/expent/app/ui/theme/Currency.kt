package com.expent.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.expent.app.core.util.MoneyUtil

/** The currently selected currency symbol, provided at the app root. */
val LocalCurrencySymbol = staticCompositionLocalOf { "₱" }

/** Formats an amount in minor units using the app's currently selected currency. */
@Composable
fun formatMoney(cents: Long): String = MoneyUtil.format(cents, symbol = LocalCurrencySymbol.current)
