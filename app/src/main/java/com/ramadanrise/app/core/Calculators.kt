package com.ramadanrise.app.core

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Qibla

// ----------------------------------------------------------------------------
// Zakat
// ----------------------------------------------------------------------------

enum class NisabBasis(val label: Tx) {
    SILVER(Tx("Silver (52.5 tola)", "چاندی (ساڑھے باون تولہ)")),
    GOLD(Tx("Gold (7.5 tola)", "سونا (ساڑھے سات تولہ)")),
}

data class ZakatInput(
    val goldTola: Double = 0.0,
    val goldRatePerTola: Double = 0.0,
    val silverTola: Double = 0.0,
    val silverRatePerTola: Double = 0.0,
    val cashAndBank: Double = 0.0,
    val businessGoods: Double = 0.0,
    val receivables: Double = 0.0,
    val debtsDue: Double = 0.0,
    val basis: NisabBasis = NisabBasis.SILVER,
)

data class ZakatResult(
    val totalAssets: Double,
    val netWealth: Double,
    val nisab: Double,
    val isDue: Boolean,
    val zakat: Double,
)

object Zakat {
    const val GOLD_NISAB_TOLA = 7.5
    const val SILVER_NISAB_TOLA = 52.5
    const val TOLA_GRAMS = 11.664
    const val RATE = 0.025

    /** Official bank-deduction nisab announced for 2026 (Profit / ProPakistani, 17 Feb 2026). */
    const val OFFICIAL_NISAB_2026_PKR = 503_529.0

    fun calculate(i: ZakatInput): ZakatResult {
        val total = i.goldTola * i.goldRatePerTola + i.silverTola * i.silverRatePerTola +
            i.cashAndBank + i.businessGoods + i.receivables
        val net = (total - i.debtsDue).coerceAtLeast(0.0)
        val nisab = when (i.basis) {
            NisabBasis.SILVER -> SILVER_NISAB_TOLA * i.silverRatePerTola
            NisabBasis.GOLD -> GOLD_NISAB_TOLA * i.goldRatePerTola
        }
        val due = nisab > 0 && net >= nisab
        return ZakatResult(total, net, nisab, due, if (due) net * RATE else 0.0)
    }
}

// ----------------------------------------------------------------------------
// Fitrana / Fidya
// ----------------------------------------------------------------------------

data class FitranaRate(val id: String, val name: Tx, val perPerson: Int)

object Fitrana {
    /**
     * Minimum per-person rates announced by Pakistan's Council of Islamic Ideology for
     * 2026 (Tribune / ProPakistani, 9 Feb 2026). Other scholars announced different
     * figures, and residents outside Punjab were told to use local prices. Update every
     * year when the new rates are announced.
     */
    const val RATES_YEAR = 2026
    val rates: List<FitranaRate> = listOf(
        FitranaRate("wheat", Tx("Wheat / flour", "گندم / آٹا"), 300),
        FitranaRate("barley", Tx("Barley", "جو"), 1_100),
        FitranaRate("dates", Tx("Dates", "کھجور"), 1_600),
        FitranaRate("raisins", Tx("Raisins", "کشمش"), 3_800),
        FitranaRate("munaqqa", Tx("Munaqqa", "منقیٰ"), 5_400),
    )

    fun fitrana(members: Int, perPerson: Int): Long = members.coerceAtLeast(0).toLong() * perPerson

    /** Fidya per missed fast equals one person's Fitrana (CII: 30 fasts × Rs 300 = Rs 9,000). */
    fun fidya(fasts: Int, perFast: Int): Long = fasts.coerceAtLeast(0).toLong() * perFast
}

// ----------------------------------------------------------------------------
// Qibla
// ----------------------------------------------------------------------------

object QiblaCalc {
    /** Bearing to the Kaaba in degrees clockwise from true north. */
    fun bearing(lat: Double, lng: Double): Double = Qibla(Coordinates(lat, lng)).direction
}
