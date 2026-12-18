package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun readStringFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Loan & Interest Tracker", appName)
    }

    @Test
    fun launchMainActivity() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        org.junit.Assert.assertNotNull(activity)
    }

    @Test
    fun verifyEmiEffectiveFromNextMonthLogic() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = com.example.data.LoanPreferences(context)
        val initialSettings = prefs.loadSettings()
        assertEquals(21500.0, initialSettings.monthlyEmiAmount, 0.01)

        // Save new EMI of 30,000 starting from next month
        val updatedSettings = com.example.data.LoanSettings(
            monthlyEmiAmount = 30000.0,
            annualRatePercent = 7.35,
            emiDueDayOfMonth = 10,
            effectiveFromNextMonth = true,
            previousEmiAmount = 21500.0
        )
        prefs.saveSettings(updatedSettings)

        val loaded = prefs.loadSettings()
        assertEquals(30000.0, loaded.monthlyEmiAmount, 0.01)
        assertEquals(21500.0, loaded.previousEmiAmount, 0.01)
        org.junit.Assert.assertTrue(loaded.effectiveFromNextMonth)
    }

    @Test
    fun verifyMonthRollForwardWhenSeptemberInterestIsLogged() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.LoanViewModel(app)
        val preSepInterestList = com.example.data.SampleData.initialTransactions.take(8)
        val settings = com.example.data.LoanSettings()

        // 1. Before Sep interest is logged (with SEP_OCT selected or pre-Oct state):
        val (sepMonth, octMonth, initialInfo) = vm.calculateCyclePair(preSepInterestList, 7.6, settings, "SEP_OCT")
        assertEquals("September 2026", sepMonth.monthName)
        assertEquals(30, sepMonth.totalDays)
        assertEquals("October 2026", octMonth.monthName)
        assertEquals(31, octMonth.totalDays)
        org.junit.Assert.assertFalse(initialInfo.hasSepInterestLogged)

        // 2. Now user logs September interest debit (e.g. 6,930 on 30 Sep)
        val updatedListWithSepInterest = preSepInterestList + listOf(
            com.example.data.LoanTransaction(
                id = 9,
                date = "30 Sep 2026",
                type = com.example.data.TransactionType.INTEREST_CHARGED,
                amount = 6930.0,
                resultingBalance = 1060933.0,
                note = "September Month-End Interest charged"
            )
        )

        // 3. After Sep interest is logged: Active cycle for OCT_NOV uses Sep closing balance
        val (thisMonthAfter, nextMonthAfter, afterInfo) = vm.calculateCyclePair(updatedListWithSepInterest, 7.6, settings, "OCT_NOV")
        assertEquals("October 2026", thisMonthAfter.monthName)
        assertEquals(31, thisMonthAfter.totalDays)
        assertEquals(1060933.0, thisMonthAfter.openingPrincipal, 0.01)

        assertEquals("November 2026", nextMonthAfter.monthName)
        assertEquals(30, nextMonthAfter.totalDays)
        org.junit.Assert.assertTrue(afterInfo.hasSepInterestLogged)
        assertEquals(6930.0, afterInfo.sepInterestAmount, 0.01)
    }

    @Test
    fun verifyAiAdvisorLiveContextGeneration() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.LoanViewModel(app)
        val context = vm.buildLiveLoanContext()
        org.junit.Assert.assertNotNull(context)
        org.junit.Assert.assertTrue(context.currentOutstandingPrincipal > 0.0)
        org.junit.Assert.assertTrue(context.annualRatePercent > 0.0)
        org.junit.Assert.assertTrue(context.dailyInterestToday > 0.0)
        org.junit.Assert.assertTrue(context.monthlyEmi > 0.0)
        org.junit.Assert.assertTrue(context.recentTransactionsSummary.isNotBlank())
        org.junit.Assert.assertTrue(context.estimatedPayoffCompletionDateText.isNotBlank())
    }

    @Test
    fun verifyAiAdvisorPrepaymentAndDailyProofExpertQueries() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.LoanViewModel(app)
        val context = vm.buildLiveLoanContext()

        // 1. Prepayment doubt
        val prepayResp = com.example.data.LocalLoanExpertEngine.generateExpertResponse(
            "What if I prepay ₹50,000 next month?",
            context
        )
        org.junit.Assert.assertTrue(prepayResp.contains("Prepayment Impact Analysis"))
        org.junit.Assert.assertTrue(prepayResp.contains("Daily Interest Reduction"))

        // 2. Daily reducing interest proof
        val dailyResp = com.example.data.LocalLoanExpertEngine.generateExpertResponse(
            "Step-by-step daily interest calculation proof",
            context
        )
        org.junit.Assert.assertTrue(dailyResp.contains("Daily-Reducing Interest Formula"))
        org.junit.Assert.assertTrue(dailyResp.contains(context.annualRatePercent.toString()))

        // 3. Payment timing doubt
        val timingResp = com.example.data.LocalLoanExpertEngine.generateExpertResponse(
            "Why is paying on the 5th better than the 25th?",
            context
        )
        org.junit.Assert.assertTrue(timingResp.contains("Payment Timing"))
        org.junit.Assert.assertTrue(timingResp.contains("5th vs the 25th"))

        // 4. "1 lakh" prepayment parsing & December interest query
        val oneLakhResp = com.example.data.LocalLoanExpertEngine.generateExpertResponse(
            "If I pay 1 lakh extra",
            context
        )
        org.junit.Assert.assertTrue(oneLakhResp.contains("1,00,000"))

        val decResp = com.example.data.LocalLoanExpertEngine.generateExpertResponse(
            "What is my December interest?",
            context
        )
        org.junit.Assert.assertTrue(decResp.contains("This Month Interest"))
        org.junit.Assert.assertTrue(decResp.contains(context.annualRatePercent.toString()))
    }

    @Test
    fun verifyTransactionAddAndDeleteBalanceRecalculation() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.LoanViewModel(app)
        val initialTxList = com.example.data.SampleData.initialTransactions
        val settings = com.example.data.LoanSettings()

        val initialSummary = vm.computeDashboardSummary(initialTxList, settings)
        val initialBalance = initialSummary.currentOutstandingPrincipal
        val lastTx = initialTxList.last()
        assertEquals(lastTx.resultingBalance, initialBalance, 0.01)

        // Add a prepayment of 50,000 using PAYMENT transaction type
        val prepaymentTx = com.example.data.LoanTransaction(
            id = 999,
            date = "15 Oct 2026",
            type = com.example.data.TransactionType.PAYMENT,
            amount = 50000.0,
            resultingBalance = initialBalance - 50000.0,
            note = "Extra principal payment"
        )
        val listWithPrepayment = initialTxList + prepaymentTx
        val updatedSummary = vm.computeDashboardSummary(listWithPrepayment, settings)

        assertEquals(initialTxList.size + 1, listWithPrepayment.size)
        assertEquals(initialBalance - 50000.0, updatedSummary.currentOutstandingPrincipal, 0.01)
        assertEquals(initialSummary.totalPaymentsMade + 50000.0, updatedSummary.totalPaymentsMade, 0.01)
        org.junit.Assert.assertTrue(updatedSummary.principalReductionPercent > initialSummary.principalReductionPercent)

        // Verify removing/deleting transaction restores original balance
        val restoredList = listWithPrepayment.filter { it.id != 999L }
        val restoredSummary = vm.computeDashboardSummary(restoredList, settings)
        assertEquals(initialTxList.size, restoredList.size)
        assertEquals(initialBalance, restoredSummary.currentOutstandingPrincipal, 0.01)
    }

    @Test
    fun verifyPrepaymentSimulatorTenureSavings() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.LoanViewModel(app)
        vm.updatePrincipalInput("1054003")
        vm.updateAnnualRate(7.35)
        vm.updateExtraPaymentInput("100000")
        vm.updateRegularMonthlyPayment("21500")

        val simResult = vm.simulatorResult.value
        org.junit.Assert.assertNotNull(simResult)
        org.junit.Assert.assertTrue("Total lifetime interest saved should be positive", simResult.totalLifetimeInterestSaved > 0.0)
        org.junit.Assert.assertTrue("Tenure months saved should be positive", simResult.monthsSaved > 0)
        org.junit.Assert.assertTrue(simResult.prepaidPayoffDateText.isNotBlank())

        // Verify simulator Dec 2026 calculation with ₹1L on 23 Dec 2026 matches 6,597.65
        val decSim = vm.calculateSimulator(
            com.example.ui.SimulatorState(
                principalInput = "1010379",
                annualRatePercent = 8.1,
                extraPaymentInput = "100000",
                daysInMonth = 31,
                regularMonthlyPaymentInput = "21500",
                plannedDateText = "23 Dec 2026",
                plannedDaysOffset = 5
            ),
            com.example.data.SampleData.initialTransactions
        )
        assertEquals(6797.37, decSim.currentMonthInterestBaseline, 0.5)
        assertEquals(6597.65, decSim.currentMonthInterestWithPrepayment, 0.5)
        assertEquals(199.73, decSim.currentMonthInterestSaved, 0.5)
    }

    @Test
    fun verifyParticularDateAccrualCalculation() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.LoanViewModel(app)
        val settings = com.example.data.LoanSettings()
        val txList = com.example.data.SampleData.initialTransactions
        val (decForecast, janForecast, _) = vm.calculateCyclePair(txList, settings.annualRatePercent, settings, "AUTO")

        val custom = com.example.ui.ParticularDateCustomState(
            selectedMonthOption = 0, // December 2026 (This Month)
            dayOfMonth = 23,
            amountInput = "100000",
            includeTenthDayPayoff = true
        )
        val result = vm.calculateParticularDateCustom(
            custom = custom,
            thisMonth = decForecast,
            nextMonth = janForecast,
            rate = settings.annualRatePercent,
            settings = settings
        )
        org.junit.Assert.assertNotNull(result)
        // Exact Dec 2026 with ₹1L on 23 Dec: 9d@7.6% + 5d@7.6% + 8d@8.1% + 9d@8.1% = 6,597.65
        assertEquals(6597.65, result.newTotalInterest, 0.5)
        assertEquals(6797.37, result.baselineInterest, 0.5)
        assertEquals(199.73, result.interestSavedInMonth, 0.5)
        assertEquals(910379.0, result.endingPrincipal, 1.0)
        assertEquals(4, result.segments.size)
    }

    @Test
    fun verifyNextMonthDynamicInterestCalculationAndCycleAdvance() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.LoanViewModel(app)
        val settings = com.example.data.LoanSettings()
        val txList = com.example.data.SampleData.initialTransactions

        // Verify October 2026 splits between 7.35% (1-14 Oct) and 7.6% (15-31 Oct)
        val (octForecast, _, octInfo) = vm.calculateCyclePair(txList, settings.annualRatePercent, settings, "OCT_NOV")
        org.junit.Assert.assertTrue(octForecast.monthName.contains("October"))
        org.junit.Assert.assertEquals(3, octForecast.segments.size)
        org.junit.Assert.assertTrue("October interest should be ~6649", octForecast.totalInterest in 6640.0..6660.0)
        org.junit.Assert.assertTrue(octInfo.hasSepInterestLogged)

        // Verify November 2026 includes 4 days at 20,52,630 (17-20 Nov)
        val (novForecast, decForecast, novInfo) = vm.calculateCyclePair(txList, settings.annualRatePercent, settings, "NOV_DEC")
        org.junit.Assert.assertTrue(novForecast.monthName.contains("November"))
        org.junit.Assert.assertTrue("November should have a 4-day segment at 20,52,630", novForecast.segments.any { it.days == 4 && kotlin.math.abs(it.principal - 2052630.0) < 1.0 })
        org.junit.Assert.assertTrue("November interest should be ~7297", novForecast.totalInterest in 7290.0..7310.0)
        org.junit.Assert.assertTrue(novInfo.isPreviousMonthInterestLogged)
        org.junit.Assert.assertTrue(decForecast.monthName.contains("December"))
    }

    @Test
    fun verifyBankTransferAndDeductionDoNotAffectEmiOrInterestTotals() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.LoanViewModel(app)
        val baseList = com.example.data.SampleData.initialTransactions.take(12) // up to 10 Nov EMI (10,24,582)
        val transferList = com.example.data.SampleData.initialTransactions.take(14) // includes 17 Nov (+10,28,048) & 21 Nov (-10,28,048)
        val fullList = com.example.data.SampleData.initialTransactions // includes 30 Nov interest (7,297) & 10 Dec EMI (21,500)
        val settings = com.example.data.LoanSettings()

        val baseSummary = vm.computeDashboardSummary(baseList, settings)
        val transferSummary = vm.computeDashboardSummary(transferList, settings)
        val fullSummary = vm.computeDashboardSummary(fullList, settings)

        assertEquals(1024582.0, transferSummary.currentOutstandingPrincipal, 0.01)
        assertEquals(baseSummary.totalPaymentsMade, transferSummary.totalPaymentsMade, 0.01)
        assertEquals(baseSummary.totalInterestCharged, transferSummary.totalInterestCharged, 0.01)
        assertEquals("31 Oct 2026 logged", transferSummary.lastInterestPeriodLabel)

        assertEquals(1010379.0, fullSummary.currentOutstandingPrincipal, 0.01)
        assertEquals("30 Nov 2026 logged", fullSummary.lastInterestPeriodLabel)
    }

    @Test
    fun verifyDateBasedInterestRateSettings() {
        val settings = com.example.data.LoanSettings(
            annualRatePercent = 8.1,
            previousAnnualRatePercent = 7.35,
            rateEffectiveDate = "15 Dec 2026",
            rateChanges = listOf(
                com.example.data.InterestRateChange("15 Oct 2026", 7.6),
                com.example.data.InterestRateChange("15 Dec 2026", 8.1)
            )
        )
        assertEquals(7.35, settings.rateForDate(2026, 10, 14), 0.001)
        assertEquals(7.6, settings.rateForDate(2026, 10, 15), 0.001)
        assertEquals(7.6, settings.rateForDate(2026, 11, 17), 0.001)
        assertEquals(7.6, settings.rateForDate(2026, 12, 14), 0.001)
        assertEquals(8.1, settings.rateForDate(2026, 12, 15), 0.001)
        assertEquals(8.1, settings.rateForDate(2026, 12, 31), 0.001)
    }

    @Test
    fun verifyChronologicalLedgerSortingByDate() {
        val outOfOrder = listOf(
            com.example.data.LoanTransaction(10L, "10 Dec 2026", com.example.data.TransactionType.PAYMENT, 21500.0, 0.0, "Dec EMI"),
            com.example.data.LoanTransaction(11L, "30 Nov 2026", com.example.data.TransactionType.INTEREST_CHARGED, 7297.0, 0.0, "Nov interest"),
            com.example.data.LoanTransaction(12L, "31 Jul 2026", com.example.data.TransactionType.INTEREST_CHARGED, 9884.0, 0.0, "Jul interest"),
            com.example.data.LoanTransaction(13L, "31 Jul 2026", com.example.data.TransactionType.PAYMENT, 295000.0, 0.0, "Jul payment")
        )
        val sorted = com.example.data.LoanRepository.sortChronologically(outOfOrder)
        assertEquals(listOf("31 Jul 2026", "31 Jul 2026", "30 Nov 2026", "10 Dec 2026"), sorted.map { it.date })
        assertEquals(com.example.data.TransactionType.PAYMENT, sorted[0].type)
        assertEquals(com.example.data.TransactionType.INTEREST_CHARGED, sorted[1].type)
    }

    @Test
    fun verifyDecemberInterestAndPayoffMonthsAt76Percent() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.LoanViewModel(app)
        val settings = com.example.data.LoanSettings()
        val txList = com.example.data.SampleData.initialTransactions

        // 1. Active cycle in AUTO is DEC_JAN
        val (decForecast, janForecast, cycleInfo) = vm.calculateCyclePair(txList, settings.annualRatePercent, settings, "AUTO")
        assertEquals("DEC_JAN", cycleInfo.activeCycleKey)
        assertEquals("December 2026", decForecast.monthName)
        assertEquals("January 2027", janForecast.monthName)

        // Exact Dec 2026 interest with rate split (7.6% 1-14 Dec, 8.1% 15-31 Dec):
        // 9d @ 10,31,879 (7.6%) + 5d @ 10,10,379 (7.6%) + 17d @ 10,10,379 (8.1%) = 6,797.65
        val expectedDecInterest =
            (1031879.0 * 0.076 / 365.0 * 9.0) +
            (1010379.0 * 0.076 / 365.0 * 5.0) +
            (1010379.0 * 0.081 / 365.0 * 17.0)
        assertEquals(expectedDecInterest, decForecast.totalInterest, 0.05)

        // 2. Add December 2026 interest and verify payoff months & summary use 8.1%
        val decInterestRounded = kotlin.math.round(expectedDecInterest)
        val listWithDecInterest = txList + com.example.data.LoanTransaction(
            id = 17L,
            date = "31 Dec 2026",
            type = com.example.data.TransactionType.INTEREST_CHARGED,
            amount = decInterestRounded,
            resultingBalance = 1010379.0 + decInterestRounded,
            note = "December Month-End Interest charged"
        )
        val summaryWithDec = vm.computeDashboardSummary(listWithDecInterest, settings)
        assertEquals(8.1, summaryWithDec.estimatedAnnualRate, 0.001)
        assertEquals(1010379.0 + decInterestRounded, summaryWithDec.currentOutstandingPrincipal, 0.01)
        assertEquals("31 Dec 2026 logged", summaryWithDec.lastInterestPeriodLabel)

        // Verify payoff months formula at 8.1%
        val monthlyRate81 = (8.1 / 100.0) / 12.0
        val expectedMonths = kotlin.math.round(
            -kotlin.math.ln(1.0 - (summaryWithDec.currentOutstandingPrincipal * monthlyRate81) / 21500.0) /
                kotlin.math.ln(1.0 + monthlyRate81)
        ).toInt()
        assertEquals(expectedMonths, summaryWithDec.estimatedPayoffMonths)

        // 3. Verify simulator also uses 8.1%
        assertEquals(8.1, vm.simulatorState.value.annualRatePercent, 0.001)

        // 4. Verify changing rate via updateLoanSettings updates forecast, payoff months, and simulator
        val newRateChanges = settings.rateChanges + com.example.data.InterestRateChange("20 Dec 2026", 8.5)
        vm.updateLoanSettings(
            emi = 21500.0,
            rate = 8.5,
            dueDay = 10,
            effectiveFromNextMonth = true,
            previousEmi = 21500.0,
            previousRate = 7.35,
            rateEffectiveDate = "20 Dec 2026",
            rateChanges = newRateChanges
        )
        assertEquals(8.5, vm.loanSettings.value.annualRatePercent, 0.001)
        assertEquals(8.5, vm.simulatorState.value.annualRatePercent, 0.001)

        val updatedSummary = vm.computeDashboardSummary(txList, vm.loanSettings.value)
        assertEquals(8.5, updatedSummary.estimatedAnnualRate, 0.001)

        val (decUpdated, _, _) = vm.calculateCyclePair(txList, 8.5, vm.loanSettings.value, "AUTO")
        val expectedDecUpdated =
            (1031879.0 * 0.076 / 365.0 * 9.0) +
            (1010379.0 * 0.076 / 365.0 * 5.0) +
            (1010379.0 * 0.081 / 365.0 * 5.0) +
            (1010379.0 * 0.085 / 365.0 * 12.0)
        assertEquals(expectedDecUpdated, decUpdated.totalInterest, 0.05)
    }
}
