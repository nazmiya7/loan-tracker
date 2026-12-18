package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.LoanSettings
import com.example.data.SampleData
import com.example.ui.ActiveCycleInfo
import com.example.ui.DashboardSummary
import com.example.ui.InterestSegment
import com.example.ui.LedgerFilter
import com.example.ui.MonthInterestBreakdown
import com.example.ui.ParticularDateCalculation
import com.example.ui.ParticularDateCustomState
import com.example.ui.PendingInterestMonth
import com.example.ui.ReminderStatusInfo
import com.example.ui.SimulatorResult
import com.example.ui.SimulatorState
import com.example.ui.components.DashboardSection
import com.example.ui.components.LedgerSection
import com.example.ui.components.MonthlyInterestForecastSection
import com.example.ui.components.SettingsSection
import com.example.ui.components.WhatIfSimulatorSection
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class GreetingScreenshotTest {

    @get:Rule val composeTestRule = createComposeRule()

    @Test
    fun dashboard_screenshot() {
        val sampleSummary = DashboardSummary(
            currentOutstandingPrincipal = 1010379.0,
            lastRecordedInterestCharged = 7297.0,
            estimatedAnnualRate = 8.1,
            totalPaymentsMade = 599500.0,
            totalInterestCharged = 48027.0,
            initialPrincipal = 1592956.0,
            principalReductionPercent = 36.6,
            estimatedPayoffMonths = 57,
            estimatedPayoffYearsMonthsText = "4 yr 9 mo",
            estimatedPayoffCompletionDateText = "Sep 2031",
            tenureMonthsSavedSoFar = 43,
            lastInterestPeriodLabel = "30 Nov 2026 logged"
        )
        val reminderStatus = ReminderStatusInfo(
            isEmiPaidThisMonth = true,
            emiPaidDate = "10 Dec 2026",
            emiPaidAmount = 21500.0,
            isInterestLoggedForPreviousMonth = true,
            interestLoggedDate = "30 Nov 2026",
            interestLoggedAmount = 7297.0,
            pendingInterestAmount = 0.0,
            currentMonthLabel = "December 2026",
            previousMonthLabel = "November 2026",
            pendingInterestMonths = emptyList()
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DashboardSection(
                    summary = sampleSummary,
                    reminderStatus = reminderStatus,
                    onUseInSimulator = {},
                    onAskAiAdvisor = {}
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
    }

    @Test
    fun ledger_screenshot() {
        composeTestRule.setContent {
            MyApplicationTheme {
                LedgerSection(
                    transactions = SampleData.initialTransactions.takeLast(6),
                    currentFilter = LedgerFilter.ALL,
                    onFilterChange = {},
                    onAddClick = {},
                    onDeleteClick = {},
                    pendingInterestMonths = emptyList(),
                    onLogPendingInterest = {}
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/ledger.png")
    }

    @Test
    fun settings_screenshot() {
        val sampleSummary = DashboardSummary(
            currentOutstandingPrincipal = 1024582.0,
            lastRecordedInterestCharged = 6649.0,
            estimatedAnnualRate = 7.6,
            totalPaymentsMade = 578000.0,
            totalInterestCharged = 40730.0,
            initialPrincipal = 1592956.0,
            principalReductionPercent = 35.7,
            lastInterestPeriodLabel = "31 Oct 2026 logged"
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                SettingsSection(
                    currentSettings = LoanSettings(),
                    dashboardSummary = sampleSummary,
                    onSaveSettings = { _, _, _, _, _, _, _, _ -> },
                    onResetSettings = {},
                    onNavigateToDashboard = {}
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/settings.png")
    }

    @Test
    fun particular_date_screenshot() {
        val decForecast = MonthInterestBreakdown(
            monthName = "December 2026",
            totalDays = 31,
            openingPrincipal = 1031879.0,
            endingPrincipal = 1010379.0,
            totalInterest = 6797.37,
            baselineInterestWithoutPrepayment = 6797.37,
            interestSaved = 0.0,
            segments = listOf(
                InterestSegment("Segment 1: Days 01 to 09 (7.60%)", "01 Dec – 09 Dec (9 days @ 7.6%)", 9, 1031879.0, 7.6 / 365.0, 214.86, 1933.71, "On 10 Dec: Scheduled EMI of ₹21,500 paid"),
                InterestSegment("Segment 2: Days 10 to 14 (7.60%)", "10 Dec – 14 Dec (5 days @ 7.6%)", 5, 1010379.0, 7.6 / 365.0, 210.38, 1051.90, "On 15 Dec: Rate changed 7.6% → 8.1% p.a."),
                InterestSegment("Segment 3: Days 15 to 31 (8.10%)", "15 Dec – 31 Dec (17 days @ 8.1%)", 17, 1010379.0, 8.1 / 365.0, 224.24, 3812.01, "Principal at month-end: ₹10,10,379")
            )
        )
        val janForecast = MonthInterestBreakdown(
            monthName = "January 2027",
            totalDays = 31,
            openingPrincipal = 1017177.0,
            endingPrincipal = 995677.0,
            totalInterest = 6920.0,
            baselineInterestWithoutPrepayment = 6920.0,
            interestSaved = 0.0,
            segments = emptyList()
        )
        val customState = ParticularDateCustomState(
            selectedMonthOption = 0,
            dayOfMonth = 23,
            amountInput = "100000",
            includeTenthDayPayoff = true
        )
        val customResult = ParticularDateCalculation(
            targetMonthName = "December 2026 (This Month)",
            totalDays = 31,
            basePrincipal = 1031879.0,
            payDateDay = 23,
            payAmount = 100000.0,
            includeTenthDay = true,
            tenthDayAmount = 21500.0,
            newTotalInterest = 6597.65,
            baselineInterest = 6797.37,
            interestSavedInMonth = 199.73,
            permanentDailySaving = 22.19,
            endingPrincipal = 910379.0,
            segments = listOf(
                InterestSegment("Segment 1: Days 1 to 9 (7.6%)", "Days 1 to 9 (9 days @ 7.6%)", 9, 1031879.0, 7.6 / 365.0, 214.86, 1933.71, "On Day 10: Scheduled 10th EMI of ₹21,500 paid"),
                InterestSegment("Segment 2: Days 10 to 14 (7.6%)", "Days 10 to 14 (5 days @ 7.6%)", 5, 1010379.0, 7.6 / 365.0, 210.38, 1051.90, "On Day 15: Rate changed 7.6% → 8.1% p.a."),
                InterestSegment("Segment 3: Days 15 to 22 (8.1%)", "Days 15 to 22 (8 days @ 8.1%)", 8, 1010379.0, 8.1 / 365.0, 224.24, 1793.89, "On Day 23: Custom payoff of ₹1,00,000 paid"),
                InterestSegment("Segment 4: Days 23 to 31 (8.1%)", "Days 23 to 31 (9 days @ 8.1%)", 9, 910379.0, 8.1 / 365.0, 202.03, 1818.26, "Month-end closing balance: ₹9,10,379")
            )
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                MonthlyInterestForecastSection(
                    thisMonthForecast = decForecast,
                    nextMonthForecast = janForecast,
                    activeCycleInfo = ActiveCycleInfo(
                        activeCycleKey = "DEC_JAN",
                        thisMonthName = "December 2026",
                        nextMonthName = "January 2027",
                        previousMonthName = "November",
                        isPreviousMonthInterestLogged = true,
                        previousMonthInterestAmount = 7297.0
                    ),
                    onSelectCycle = {},
                    customState = customState,
                    customResult = customResult,
                    onSelectCustomMonth = {},
                    onCustomDayChange = {},
                    onCustomAmountChange = {},
                    onToggleIncludeTenthDay = {},
                    onLogCustomPayment = {},
                    onNavigateToSimulator = {}
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/particular_date.png")
    }

    @Test
    fun simulator_screenshot() {
        val simState = SimulatorState(
            principalInput = "1010379",
            annualRatePercent = 8.1,
            extraPaymentInput = "100000",
            daysInMonth = 31,
            regularMonthlyPaymentInput = "21500",
            plannedDateText = "23 Dec 2026",
            plannedDaysOffset = 5
        )
        val simResult = SimulatorResult(
            currentPrincipal = 1010379.0,
            extraPayment = 100000.0,
            newPrincipal = 910379.0,
            dailyInterestCurrent = 224.24,
            dailyInterestAfterPrepayment = 202.05,
            dailyInterestSaved = 22.19,
            plannedDateText = "23 Dec 2026",
            daysUntilPlannedDate = 5,
            accruedInterestTillPlannedDate = 1121.20,
            settlementPayoffAmountOnPlannedDate = 1011500.20,
            currentMonthName = "December",
            nextMonthName = "January",
            currentMonthShort = "Dec",
            nextMonthShort = "Jan",
            previousMonthName = "November",
            currentMonthInterestBaseline = 6797.37,
            currentMonthInterestWithPrepayment = 6597.65,
            currentMonthInterestSaved = 199.73,
            nextMonthInterestBaseline = 6920.0,
            nextMonthInterestWithPrepayment = 6232.0,
            nextMonthInterestSaved = 688.0,
            nextMonthPart1Days = 9,
            nextMonthPart1Interest = 2020.0,
            nextMonthPart2Days = 22,
            nextMonthPart2InterestBaseline = 4900.0,
            nextMonthPart2InterestPrepaid = 4212.0,
            nextMonthBalanceAfterEmi = 995677.0,
            nextMonthBalanceAfterEmiAndPrepay = 895677.0,
            regularMonthsToPayoff = 57,
            regularYearsMonthsText = "4 yr 9 mo",
            regularPayoffDateText = "Sep 2031",
            prepaidMonthsToPayoff = 50,
            prepaidYearsMonthsText = "4 yr 2 mo",
            prepaidPayoffDateText = "Feb 2031",
            monthsSaved = 7,
            totalLifetimeInterestSaved = 50500.0,
            isRegularPayoffPossible = true,
            requiredMonthlyToPayoffByPlannedDate = 1010379.0,
            nextMonthStartingPrincipal = 916977.0
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                WhatIfSimulatorSection(
                    state = simState,
                    result = simResult,
                    onPrincipalChange = {},
                    onRateChange = {},
                    onExtraPaymentChange = {},
                    onDaysChange = {},
                    onRegularEmiChange = {},
                    onPlannedDaysOffsetChange = {},
                    onCustomPlannedDateChange = { _, _ -> },
                    onSyncCurrentBalance = {},
                    latestLedgerBalance = 1010379.0
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/simulator.png")
    }
}
