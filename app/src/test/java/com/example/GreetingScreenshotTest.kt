package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.LoanSettings
import com.example.data.SampleData
import com.example.ui.DashboardSummary
import com.example.ui.LedgerFilter
import com.example.ui.PendingInterestMonth
import com.example.ui.ReminderStatusInfo
import com.example.ui.components.DashboardSection
import com.example.ui.components.LedgerSection
import com.example.ui.components.SettingsSection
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
}
