package com.bhopala.hishob.domain

import com.bhopala.hishob.data.BhadaMode
import com.bhopala.hishob.data.DalaliMode
import com.bhopala.hishob.data.InputMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Single Source of Truth for all Lilav & Pickup Cash Split calculations (Indian ₹ only).
 * Pure Kotlin — zero Android dependencies.
 */
data class LotCalculation(
    val totalCrates: Int,
    val hamaliPerCrate: Double,
    val dalaliMode: DalaliMode,
    val dalaliValue: Double,
    val bhadaMode: BhadaMode,
    val bhadaValue: Double,
    val bhadaPerCrate: Double,
    val hamaliTotal: Double,
    val dalaliTotal: Double,
    val bhadaTotal: Double,
    val grossTotal: Double,
    val cashAfterHamali: Double, // Counter cash (after hamali & dalali)
    val rateAfterHamali: Double, // Per crate after hamali & dalali (before bhada)
    val netPerCrate: Double,     // Final per crate after hamali, dalali & bhada
    val hasEnteredValue: Boolean
) {
    val totalMandiCut: Double get() = hamaliTotal + dalaliTotal
    val netLotTotal: Double get() = if (hasEnteredValue && totalCrates > 0) cashAfterHamali - bhadaTotal else 0.0
    fun farmerBhada(crates: Int): Double = crates * bhadaPerCrate
    fun farmerNet(crates: Int): Double = crates * netPerCrate
}

object LilavMath {
    fun calculateLot(
        totalCrates: Int,
        inputMode: InputMode,
        enteredValue: Double,
        hamaliPerCrate: Double,
        bhadaPerCrate: Double,
        bhadaMode: BhadaMode = BhadaMode.PER_CRATE,
        dalaliMode: DalaliMode = DalaliMode.PERCENT,
        dalaliValue: Double = 0.0
    ): LotCalculation {
        val safeCrates = totalCrates.coerceAtLeast(0)
        val safeHamali = hamaliPerCrate.coerceAtLeast(0.0)
        val safeBhada = bhadaPerCrate.coerceAtLeast(0.0)
        val safeDalali = when (dalaliMode) {
            DalaliMode.PERCENT -> dalaliValue.coerceIn(0.0, 99.0)
            DalaliMode.PER_CRATE -> dalaliValue.coerceAtLeast(0.0)
        }
        val safeInput = enteredValue.coerceAtLeast(0.0)
        val hasInput = safeInput > 0.0

        if (safeCrates <= 0) {
            return LotCalculation(
                totalCrates = 0,
                hamaliPerCrate = safeHamali,
                dalaliMode = dalaliMode,
                dalaliValue = safeDalali,
                bhadaMode = bhadaMode,
                bhadaValue = safeBhada,
                bhadaPerCrate = if (bhadaMode == BhadaMode.PER_CRATE) safeBhada else 0.0,
                hamaliTotal = 0.0,
                dalaliTotal = 0.0,
                bhadaTotal = 0.0,
                grossTotal = 0.0,
                cashAfterHamali = 0.0,
                rateAfterHamali = 0.0,
                netPerCrate = 0.0,
                hasEnteredValue = hasInput
            )
        }

        val bhadaTotal = when (bhadaMode) {
            BhadaMode.PER_CRATE -> safeCrates * safeBhada
            BhadaMode.FLAT_TRIP -> safeBhada
        }
        val effectiveBhadaPerCrate = bhadaTotal / safeCrates
        val hamaliTotal = safeCrates * safeHamali

        if (!hasInput) {
            return LotCalculation(
                totalCrates = safeCrates,
                hamaliPerCrate = safeHamali,
                dalaliMode = dalaliMode,
                dalaliValue = safeDalali,
                bhadaMode = bhadaMode,
                bhadaValue = safeBhada,
                bhadaPerCrate = effectiveBhadaPerCrate,
                hamaliTotal = hamaliTotal,
                dalaliTotal = 0.0,
                bhadaTotal = bhadaTotal,
                grossTotal = 0.0,
                cashAfterHamali = 0.0,
                rateAfterHamali = 0.0,
                netPerCrate = 0.0,
                hasEnteredValue = false
            )
        }

        val grossTotal: Double
        val dalaliTotal: Double
        val cashAfterMandiCut: Double

        when (inputMode) {
            InputMode.CASH -> {
                // Counter cash received is treated as already after hamali & dalali.
                cashAfterMandiCut = safeInput
                grossTotal = when (dalaliMode) {
                    DalaliMode.PERCENT -> {
                        val factor = (1.0 - safeDalali / 100.0).coerceAtLeast(0.01)
                        (cashAfterMandiCut + hamaliTotal) / factor
                    }
                    DalaliMode.PER_CRATE -> cashAfterMandiCut + hamaliTotal + (safeCrates * safeDalali)
                }
                dalaliTotal = (grossTotal - cashAfterMandiCut - hamaliTotal).coerceAtLeast(0.0)
            }
            InputMode.RATE -> {
                grossTotal = safeCrates * safeInput
                dalaliTotal = when (dalaliMode) {
                    DalaliMode.PERCENT -> grossTotal * safeDalali / 100.0
                    DalaliMode.PER_CRATE -> safeCrates * safeDalali
                }
                cashAfterMandiCut = grossTotal - hamaliTotal - dalaliTotal
            }
        }

        val rateAfterMandiCut = cashAfterMandiCut / safeCrates
        // Always deduct bhada when user entered a sale rate/cash, even if net becomes negative (owed).
        val netPerCrate = rateAfterMandiCut - effectiveBhadaPerCrate

        return LotCalculation(
            totalCrates = safeCrates,
            hamaliPerCrate = safeHamali,
            dalaliMode = dalaliMode,
            dalaliValue = safeDalali,
            bhadaMode = bhadaMode,
            bhadaValue = safeBhada,
            bhadaPerCrate = effectiveBhadaPerCrate,
            hamaliTotal = hamaliTotal,
            dalaliTotal = dalaliTotal,
            bhadaTotal = bhadaTotal,
            grossTotal = grossTotal,
            cashAfterHamali = cashAfterMandiCut,
            rateAfterHamali = rateAfterMandiCut,
            netPerCrate = netPerCrate,
            hasEnteredValue = true
        )
    }

    /** Formats Indian Rupees with proper negative placement: -₹8 instead of ₹-8. */
    fun formatRs(value: Double): String {
        val rounded = value.roundToLong()
        return if (rounded < 0L) "-₹${abs(rounded)}" else "₹$rounded"
    }

    /** Formats numeric text cleanly with dot decimal separator for editable inputs. */
    fun formatRsPlain(value: Double): String {
        val isWhole = abs(value - value.roundToInt()) < 0.01
        return if (isWhole) value.roundToInt().toString() else String.format(Locale.ROOT, "%.2f", value)
    }

    fun formatDalaliLabel(mode: DalaliMode, value: Double): String {
        return when (mode) {
            DalaliMode.PERCENT -> "${formatRsPlain(value)}%"
            DalaliMode.PER_CRATE -> "${formatRs(value)}/क्रेट"
        }
    }

    fun formatBhadaLabel(mode: BhadaMode, value: Double): String {
        return when (mode) {
            BhadaMode.PER_CRATE -> "${formatRs(value)}/क्रेट"
            BhadaMode.FLAT_TRIP -> "${formatRs(value)} (एकूण गाडी)"
        }
    }

    fun deductionHeaderLine(
        hamaliPerCrate: Double,
        dalaliMode: DalaliMode,
        dalaliValue: Double,
        bhadaMode: BhadaMode,
        bhadaValue: Double
    ): String {
        val parts = mutableListOf<String>()
        parts.add("हमाली: ${formatRs(hamaliPerCrate)}/क्रेट")
        if (dalaliValue > 0.0) {
            parts.add("दलाली: ${formatDalaliLabel(dalaliMode, dalaliValue)}")
        }
        parts.add("भाडे: ${formatBhadaLabel(bhadaMode, bhadaValue)}")
        return parts.joinToString(" · ")
    }

    fun buildSimpleSlip(
        date: String,
        lot: LotCalculation,
        rows: List<Triple<String, Int, Boolean>>, // (name, crates, paid)
        gradeLabel: String? = null
    ): String {
        val sb = StringBuilder()
        sb.appendLine("भोपळा लिलाव हिशोब ($date)")
        if (!gradeLabel.isNullOrBlank()) sb.appendLine("दर्जा: $gradeLabel")
        sb.appendLine(deductionHeaderLine(lot.hamaliPerCrate, lot.dalaliMode, lot.dalaliValue, lot.bhadaMode, lot.bhadaValue))
        sb.appendLine("-------------------")
        sb.appendLine("एकूण क्रेट: ${lot.totalCrates}")
        if (lot.grossTotal > 0.0) sb.appendLine("मूळ विक्री: ${formatRs(lot.grossTotal)}")
        if (lot.hamaliTotal > 0.0) sb.appendLine("हमाली वजा: ${formatRs(lot.hamaliTotal)}")
        if (lot.dalaliTotal > 0.0) sb.appendLine("दलाली वजा: ${formatRs(lot.dalaliTotal)}")
        sb.appendLine("काउंटर रोख: ${formatRs(lot.cashAfterHamali)} (${formatRs(lot.rateAfterHamali)}/क्रेट)")
        sb.appendLine("पिकअप भाडे: ${formatRs(lot.bhadaTotal)} (${formatRs(lot.bhadaPerCrate)}/क्रेट)")
        sb.appendLine("निव्वळ दर: ${formatRs(lot.netPerCrate)}/क्रेट")
        if (rows.isNotEmpty()) {
            sb.appendLine()
            var assignedCrates = 0
            rows.forEach { (name, crates, paid) ->
                assignedCrates += crates
                val net = lot.farmerNet(crates)
                val status = if (paid) " [दिले]" else ""
                sb.appendLine("• $name ($crates क्रेट): ${formatRs(net)}$status")
            }
            if (assignedCrates != lot.totalCrates) {
                val diffCrates = lot.totalCrates - assignedCrates
                sb.appendLine("टीप: ${abs(diffCrates)} क्रेटचा फरक (${formatRs(diffCrates * lot.netPerCrate)})")
            }
        }
        sb.appendLine("-------------------")
        sb.append("शेतकऱ्यांत एकूण वाटप: ${formatRs(lot.netLotTotal)}")
        return sb.toString()
    }

    fun buildMatrixSlip(
        date: String,
        lotA: LotCalculation,
        lotB: LotCalculation,
        lotC: LotCalculation,
        rows: List<MatrixSlipRow>
    ): String {
        val totalCrates = lotA.totalCrates + lotB.totalCrates + lotC.totalCrates
        val totalGross = lotA.grossTotal + lotB.grossTotal + lotC.grossTotal
        val totalHamali = lotA.hamaliTotal + lotB.hamaliTotal + lotC.hamaliTotal
        val totalDalali = lotA.dalaliTotal + lotB.dalaliTotal + lotC.dalaliTotal
        val totalCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
        val totalBhada = lotA.bhadaTotal + lotB.bhadaTotal + lotC.bhadaTotal
        val totalNet = totalCash - totalBhada

        val sb = StringBuilder()
        sb.appendLine("भोपळा लिलाव हिशोब - तक्ता ($date)")
        sb.appendLine(deductionHeaderLine(lotA.hamaliPerCrate, lotA.dalaliMode, lotA.dalaliValue, lotA.bhadaMode, lotA.bhadaValue))
        sb.appendLine("-------------------")
        if (lotA.totalCrates > 0) sb.appendLine("A चांगला (${lotA.totalCrates}): निव्वळ ${formatRs(lotA.netPerCrate)}/क्रेट")
        if (lotB.totalCrates > 0) sb.appendLine("B वाकडा (${lotB.totalCrates}): निव्वळ ${formatRs(lotB.netPerCrate)}/क्रेट")
        if (lotC.totalCrates > 0) sb.appendLine("C बदला (${lotC.totalCrates}): निव्वळ ${formatRs(lotC.netPerCrate)}/क्रेट")
        if (rows.isNotEmpty()) {
            sb.appendLine()
            rows.forEach { r ->
                val tc = r.cratesA + r.cratesB + r.cratesC
                if (tc > 0) {
                    val net = lotA.farmerNet(r.cratesA) + lotB.farmerNet(r.cratesB) + lotC.farmerNet(r.cratesC)
                    val breakdown = buildList {
                        if (r.cratesA > 0) add("A:${r.cratesA}")
                        if (r.cratesB > 0) add("B:${r.cratesB}")
                        if (r.cratesC > 0) add("C:${r.cratesC}")
                    }.joinToString(" ")
                    val status = if (r.paid) " [दिले]" else ""
                    sb.appendLine("• ${r.name} ($breakdown = $tc): ${formatRs(net)}$status")
                }
            }
        }
        sb.appendLine("-------------------")
        if (totalGross > 0.0) sb.appendLine("मूळ विक्री: ${formatRs(totalGross)}")
        if (totalHamali > 0.0) sb.appendLine("हमाली वजा: ${formatRs(totalHamali)}")
        if (totalDalali > 0.0) sb.appendLine("दलाली वजा: ${formatRs(totalDalali)}")
        sb.appendLine("काउंटर रोख: ${formatRs(totalCash)}")
        sb.appendLine("पिकअप भाडे ($totalCrates क्रेट): ${formatRs(totalBhada)}")
        sb.append("शेतकऱ्यांत एकूण वाटप: ${formatRs(totalNet)}")
        return sb.toString()
    }

    data class MatrixSlipRow(
        val name: String,
        val cratesA: Int,
        val cratesB: Int,
        val cratesC: Int,
        val paid: Boolean
    )
}
