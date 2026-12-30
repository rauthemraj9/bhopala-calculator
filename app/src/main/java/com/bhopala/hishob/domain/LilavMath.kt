package com.bhopala.hishob.domain

import com.bhopala.hishob.data.InputMode
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Single Source of Truth for all Lilav & Pickup Cash Split calculations.
 * Pure Kotlin — zero Android dependencies.
 */
data class LotCalculation(
    val totalCrates: Int,
    val hamaliPerCrate: Double,
    val bhadaPerCrate: Double,
    val hamaliTotal: Double,
    val bhadaTotal: Double,
    val grossTotal: Double,
    val cashAfterHamali: Double,
    val rateAfterHamali: Double,
    val netPerCrate: Double
) {
    fun farmerBhada(crates: Int): Double = crates * bhadaPerCrate
    fun farmerNet(crates: Int): Double = crates * netPerCrate
}

object LilavMath {
    fun calculateLot(
        totalCrates: Int,
        inputMode: InputMode,
        enteredValue: Double,
        hamaliPerCrate: Double,
        bhadaPerCrate: Double
    ): LotCalculation {
        val safeCrates = totalCrates.coerceAtLeast(0)
        val safeHamali = hamaliPerCrate.coerceAtLeast(0.0)
        val safeBhada = bhadaPerCrate.coerceAtLeast(0.0)
        val safeInput = enteredValue.coerceAtLeast(0.0)

        if (safeCrates <= 0) {
            return LotCalculation(
                totalCrates = 0,
                hamaliPerCrate = safeHamali,
                bhadaPerCrate = safeBhada,
                hamaliTotal = 0.0,
                bhadaTotal = 0.0,
                grossTotal = 0.0,
                cashAfterHamali = 0.0,
                rateAfterHamali = 0.0,
                netPerCrate = 0.0
            )
        }

        val hamaliTotal = safeCrates * safeHamali
        val bhadaTotal = safeCrates * safeBhada

        val grossTotal: Double
        val cashAfterHamali: Double

        when (inputMode) {
            InputMode.CASH -> {
                cashAfterHamali = safeInput
                grossTotal = if (cashAfterHamali > 0.0) cashAfterHamali + hamaliTotal else 0.0
            }
            InputMode.RATE -> {
                grossTotal = safeCrates * safeInput
                cashAfterHamali = max(0.0, grossTotal - hamaliTotal)
            }
        }

        val rateAfterHamali = cashAfterHamali / safeCrates
        val netPerCrate = if (cashAfterHamali > 0.0) rateAfterHamali - safeBhada else 0.0

        return LotCalculation(
            totalCrates = safeCrates,
            hamaliPerCrate = safeHamali,
            bhadaPerCrate = safeBhada,
            hamaliTotal = hamaliTotal,
            bhadaTotal = bhadaTotal,
            grossTotal = grossTotal,
            cashAfterHamali = cashAfterHamali,
            rateAfterHamali = rateAfterHamali,
            netPerCrate = netPerCrate
        )
    }

    fun formatRs(value: Double): String {
        val rounded = value.roundToLong()
        return "₹$rounded"
    }

    fun formatRsPlain(value: Double): String {
        val isWhole = kotlin.math.abs(value - value.roundToInt()) < 0.01
        return if (isWhole) value.roundToInt().toString() else String.format("%.2f", value)
    }

    fun buildSimpleSlip(
        lot: LotCalculation,
        rows: List<Pair<String, Int>>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("भोपळा लिलाव हिशोब")
        sb.appendLine("हमाली: ${formatRs(lot.hamaliPerCrate)}/क्रेट · भाडे: ${formatRs(lot.bhadaPerCrate)}/क्रेट")
        sb.appendLine("-------------------")
        sb.appendLine("एकूण क्रेट: ${lot.totalCrates}")
        sb.appendLine("काउंटर रोख: ${formatRs(lot.cashAfterHamali)} → ${formatRs(lot.netPerCrate)}/क्रेट")
        if (rows.isNotEmpty()) {
            sb.appendLine()
            rows.forEach { (name, crates) ->
                val net = lot.farmerNet(crates)
                sb.appendLine("• $name ($crates): ${formatRs(net)}")
            }
        }
        sb.appendLine("-------------------")
        sb.appendLine("पिकअप भाडे (${lot.totalCrates} क्रेट): ${formatRs(lot.bhadaTotal)}")
        sb.append("एकूण रोख: ${formatRs(lot.cashAfterHamali)}")
        return sb.toString()
    }
}
