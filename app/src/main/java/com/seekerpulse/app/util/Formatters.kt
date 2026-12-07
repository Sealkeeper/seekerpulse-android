package com.seekerpulse.app.util

import java.util.Locale
import kotlin.math.abs

/**
 * Compact financial and address formatting utilities for mobile screens.
 */
object Formatters {
    fun formatUsdPrice(price: Double): String {
        if (price <= 0.0) return "$0.00"
        return when {
            price >= 1000.0 -> String.format(Locale.US, "$%,.2f", price)
            price >= 1.0 -> String.format(Locale.US, "$%.3f", price)
            price >= 0.01 -> String.format(Locale.US, "$%.4f", price)
            price >= 0.0001 -> String.format(Locale.US, "$%.6f", price)
            else -> String.format(Locale.US, "$%.8f", price)
        }
    }

    fun formatCompactUsd(amount: Double): String {
        if (amount <= 0.0) return "$0"
        val absVal = abs(amount)
        return when {
            absVal >= 1_000_000_000.0 -> String.format(Locale.US, "$%.2fB", amount / 1_000_000_000.0)
            absVal >= 1_000_000.0 -> String.format(Locale.US, "$%.2fM", amount / 1_000_000.0)
            absVal >= 1_000.0 -> String.format(Locale.US, "$%.1fK", amount / 1_000.0)
            else -> String.format(Locale.US, "$%.0f", amount)
        }
    }

    fun formatPercent(pct: Double?): String {
        if (pct == null) return "N/A"
        val sign = if (pct >= 0) "+" else ""
        return String.format(Locale.US, "%s%.2f%%", sign, pct)
    }

    fun shortenAddress(address: String, head: Int = 6, tail: Int = 6): String {
        if (address.length <= head + tail + 3) return address
        return "${address.take(head)}...${address.takeLast(tail)}"
    }

    fun formatSupply(rawSupply: String, decimals: Int): String {
        val raw = rawSupply.toBigDecimalOrNull() ?: return rawSupply
        val divisor = java.math.BigDecimal.TEN.pow(decimals.coerceIn(0, 18))
        val scaled = raw.divide(divisor, 2, java.math.RoundingMode.DOWN).toDouble()
        return when {
            scaled >= 1_000_000_000.0 -> String.format(Locale.US, "%.2fB", scaled / 1_000_000_000.0)
            scaled >= 1_000_000.0 -> String.format(Locale.US, "%.2fM", scaled / 1_000_000.0)
            scaled >= 1_000.0 -> String.format(Locale.US, "%.2fK", scaled / 1_000.0)
            else -> String.format(Locale.US, "%.2f", scaled)
        }
    }
}
