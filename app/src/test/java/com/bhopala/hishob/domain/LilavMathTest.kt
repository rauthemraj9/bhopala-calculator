package com.bhopala.hishob.domain

import com.bhopala.hishob.data.BhadaMode
import com.bhopala.hishob.data.DalaliMode
import com.bhopala.hishob.data.InputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LilavMathTest {

    @Test
    fun rateMode_deductsHamaliAndBhadaAccurately() {
        val lot = LilavMath.calculateLot(
            totalCrates = 10,
            inputMode = InputMode.RATE,
            enteredValue = 200.0,
            hamaliPerCrate = 3.0,
            bhadaPerCrate = 25.0
        )
        assertEquals(2000.0, lot.grossTotal, 0.001)
        assertEquals(30.0, lot.hamaliTotal, 0.001)
        assertEquals(0.0, lot.dalaliTotal, 0.001)
        assertEquals(1970.0, lot.cashAfterHamali, 0.001)
        assertEquals(197.0, lot.rateAfterHamali, 0.001)
        assertEquals(250.0, lot.bhadaTotal, 0.001)
        assertEquals(172.0, lot.netPerCrate, 0.001)
        assertEquals(1720.0, lot.netLotTotal, 0.001)
    }

    @Test
    fun rateMode_deductsPercentDalaliHamaliAndBhada() {
        val lot = LilavMath.calculateLot(
            totalCrates = 10,
            inputMode = InputMode.RATE,
            enteredValue = 200.0,
            hamaliPerCrate = 3.0,
            bhadaPerCrate = 25.0,
            dalaliMode = DalaliMode.PERCENT,
            dalaliValue = 5.0
        )
        // Gross = 2000, Hamali = 30, Dalali (5%) = 100 -> Counter cash = 1870 -> Bhada = 250 -> Net = 1620
        assertEquals(2000.0, lot.grossTotal, 0.001)
        assertEquals(100.0, lot.dalaliTotal, 0.001)
        assertEquals(1870.0, lot.cashAfterHamali, 0.001)
        assertEquals(162.0, lot.netPerCrate, 0.001)
        assertEquals(1620.0, lot.netLotTotal, 0.001)
    }

    @Test
    fun rateMode_deductsPerCrateDalali() {
        val lot = LilavMath.calculateLot(
            totalCrates = 20,
            inputMode = InputMode.RATE,
            enteredValue = 150.0,
            hamaliPerCrate = 3.0,
            bhadaPerCrate = 25.0,
            dalaliMode = DalaliMode.PER_CRATE,
            dalaliValue = 5.0
        )
        // Per crate net: 150 - 3 - 5 - 25 = 117
        assertEquals(100.0, lot.dalaliTotal, 0.001)
        assertEquals(117.0, lot.netPerCrate, 0.001)
        assertEquals(2340.0, lot.netLotTotal, 0.001)
    }

    @Test
    fun cashMode_onlyDeductsBhadaAndReconstructsGross() {
        val lot = LilavMath.calculateLot(
            totalCrates = 10,
            inputMode = InputMode.CASH,
            enteredValue = 1970.0,
            hamaliPerCrate = 3.0,
            bhadaPerCrate = 25.0
        )
        assertEquals(2000.0, lot.grossTotal, 0.001)
        assertEquals(1970.0, lot.cashAfterHamali, 0.001)
        assertEquals(197.0, lot.rateAfterHamali, 0.001)
        assertEquals(172.0, lot.netPerCrate, 0.001)
    }

    @Test
    fun flatTripBhada_splitsAcrossTotalCrates() {
        val lot = LilavMath.calculateLot(
            totalCrates = 20,
            inputMode = InputMode.RATE,
            enteredValue = 200.0,
            hamaliPerCrate = 3.0,
            bhadaPerCrate = 800.0,
            bhadaMode = BhadaMode.FLAT_TRIP
        )
        // Bhada = 800 / 20 = 40/crate; net = 200 - 3 - 40 = 157/crate
        assertEquals(800.0, lot.bhadaTotal, 0.001)
        assertEquals(40.0, lot.bhadaPerCrate, 0.001)
        assertEquals(157.0, lot.netPerCrate, 0.001)
        assertEquals(3140.0, lot.netLotTotal, 0.001)
    }

    @Test
    fun lowRateEqualToHamali_stillDeductsBhadaAccurately() {
        val lot = LilavMath.calculateLot(
            totalCrates = 10,
            inputMode = InputMode.RATE,
            enteredValue = 3.0,
            hamaliPerCrate = 3.0,
            bhadaPerCrate = 25.0
        )
        assertEquals(0.0, lot.cashAfterHamali, 0.001)
        assertEquals(-25.0, lot.netPerCrate, 0.001)
        assertEquals(-250.0, lot.netLotTotal, 0.001)
    }

    @Test
    fun formatRs_placesMinusBeforeRupeeSymbol() {
        assertEquals("-₹8", LilavMath.formatRs(-8.0))
        assertEquals("₹0", LilavMath.formatRs(0.0))
        assertEquals("₹172", LilavMath.formatRs(172.4))
    }

    @Test
    fun buildSimpleSlip_includesDeductionsAndMismatchNote() {
        val lot = LilavMath.calculateLot(
            totalCrates = 10,
            inputMode = InputMode.RATE,
            enteredValue = 200.0,
            hamaliPerCrate = 3.0,
            bhadaPerCrate = 25.0,
            dalaliMode = DalaliMode.PERCENT,
            dalaliValue = 5.0
        )
        val slip = LilavMath.buildSimpleSlip(
            date = "2026-12-31",
            lot = lot,
            rows = listOf(Triple("राम", 8, true)),
            gradeLabel = "A चांगला"
        )
        assertTrue(slip.contains("दलाली"))
        assertTrue(slip.contains("[दिले]"))
        assertTrue(slip.contains("2 क्रेटचा फरक"))
        assertTrue(slip.contains("₹1620"))
    }
}
