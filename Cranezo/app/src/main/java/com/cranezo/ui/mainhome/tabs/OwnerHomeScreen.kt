package com.cranezo.ui.mainhome.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Work
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cranezo.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.cranezo.ui.components.CommonGradientButton
import com.cranezo.ui.components.GlassCard
import com.cranezo.ui.components.ScreenBackground
import com.cranezo.ui.mainhome.components.CurvedHero
import com.cranezo.ui.mainhome.components.HomeHeader
import com.cranezo.ui.mainhome.components.InfoBlue
import com.cranezo.ui.mainhome.components.QuickActionTile
import com.cranezo.ui.mainhome.components.SectionTitle
import com.cranezo.ui.mainhome.components.StatTile
import com.cranezo.ui.mainhome.components.SuccessGreen
import com.cranezo.ui.mainhome.components.TwoColumnRow
import com.cranezo.ui.mainhome.components.twoDigits
import com.cranezo.ui.mainhome.model.Dest
import com.cranezo.ui.mainhome.model.MainHomeUiState
import com.cranezo.ui.theme.*
import com.cranezo.ui.components.Textview
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.ui.draw.clip

@Composable
fun OwnerHomeScreen(
    state: MainHomeUiState,
    onNavigate: (String) -> Unit = {},
    onAddCrane: () -> Unit = {}
) {
    val fleet = state.owner.fleet

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        CurvedHero {
            Column {
                HomeHeader(
                    name = state.userName.ifBlank { stringResource(R.string.home_owner_default_name) },
                    subtitle = stringResource(R.string.home_owner_subtitle)
                )
                Spacer(modifier = Modifier.height(dimen_16))
                Textview(
                    stringResource(R.string.home_todays_earnings_caption),
                    size = font_11,
                    color = appColors.textSecondary
                )
                Textview(
                    state.owner.todaysEarnings,
                    size = font_26,
                    color = appColors.primaryText,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }
        }

    Column(
        modifier = Modifier
            .padding(horizontal = dimen_20)
            .padding(top = dimen_16, bottom = dimen_16),
        verticalArrangement = Arrangement.spacedBy(CardGap)
    ) {

        // banners the admin made for owners
        com.cranezo.ui.customerhome.RoleBanners()

        // Subscription: the free trial, a due date that is near (red), overdue or expired. Nothing when all is well.
        val subContext = androidx.compose.ui.platform.LocalContext.current
        val subRed = state.owner.subLevel == "red"
        // The plan itself (name, due date) lives in My Profile. Home only warns when the plan is ending soon, overdue or expired.
        if (subRed && state.owner.subMessage.isNotBlank()) {
            val tone = if (subRed) androidx.compose.ui.graphics.Color(0xFFEF4444) else AmberPrimary
            GlassCard(
                contentPadding = dimen_14, borderColor = tone,
                onClick = { subContext.startActivity(com.cranezo.ui.subscription.SubscriptionActivity.intent(subContext)) }
            ) {
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (state.owner.subPlanLabel.isNotBlank()) {
                            Textview(
                                stringResource(R.string.sub_plan_line, state.owner.subPlanLabel), size = font_16, color = appColors.textPrimary,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                            if (state.owner.subDueAt.isNotBlank()) {
                                Textview(
                                    stringResource(R.string.sub_due_on, com.cranezo.utils.formatServerDate(state.owner.subDueAt)),
                                    size = font_12, color = appColors.textSecondary
                                )
                            }
                        }
                        if (state.owner.subMessage.isNotBlank()) {
                            Textview(
                                state.owner.subMessage, size = font_13, color = if (subRed) tone else appColors.textPrimary,
                                fontWeight = if (subRed) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal
                            )
                        }
                        Textview(stringResource(R.string.sub_home_action), size = font_12, color = appColors.textSecondary)
                    }
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null, tint = tone
                    )
                }
            }
        }

        // Money to pay the operators: first thing on the dashboard, highlighted with a badge while something is unpaid
        val dueContext = androidx.compose.ui.platform.LocalContext.current
        if (state.owner.dueOperators > 0) {
            GlassCard(
                contentPadding = dimen_14, borderColor = androidx.compose.ui.graphics.Color(0xFFEF4444),
                onClick = {
                    dueContext.startActivity(
                        com.cranezo.ui.finance.FinanceActivity.intent(dueContext, com.cranezo.ui.finance.FinanceRoutes.OPERATOR_DUES)
                    )
                }
            ) {
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Textview(
                            stringResource(R.string.home_pay_operators_title), size = font_16, color = appColors.textPrimary,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        Textview(
                            text = if (state.owner.dueAmount > 0) stringResource(
                                R.string.home_pay_operators_amount, com.cranezo.utils.formatAmount(state.owner.dueAmount),
                                state.owner.dueOperators, state.owner.dueJobs
                            ) else stringResource(R.string.home_pay_operators_set_commission, state.owner.dueJobsNoCommission),
                            size = font_12, color = appColors.textSecondary
                        )
                    }
                    // red badge: how many operators are waiting to be paid
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.size(dimen_28).clip(androidx.compose.foundation.shape.CircleShape)
                            .background(androidx.compose.ui.graphics.Color(0xFFEF4444)),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        Textview(state.owner.dueOperators.toString(), size = font_13, color = androidx.compose.ui.graphics.Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(dimen_8))
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null, tint = androidx.compose.ui.graphics.Color(0xFFEF4444)
                    )
                }
            }
        }

        // operators who were quiet for days or removed the app
        if (state.owner.attention.isNotEmpty()) {
            GlassCard(contentPadding = dimen_14, borderColor = androidx.compose.ui.graphics.Color(0xFFEF4444)) {
                Textview(stringResource(R.string.owner_attention_title), size = font_15, color = appColors.textPrimary, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                state.owner.attention.take(5).forEach { Textview("• $it", size = font_12, color = appColors.textSecondary) }
            }
        }

        // The Detailed report moved to My Profile. The "Pay operators" card above shows only while an operator is waiting to be paid.

        // The two things an owner acts on first, at the top: customer requests near the cranes (scroll sideways),
        // and paid jobs still waiting for an operator
        OwnerActionSection(state, onNavigate)

        // Quick Actions: Add Crane (highlighted), My Cranes, Jobs, Earnings
        Column {
            Textview(
                stringResource(R.string.home_quick_actions),
                size = font_16,
                color = appColors.textPrimary,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(dimen_2))
            Textview(
                stringResource(R.string.home_quick_actions_subtitle),
                size = font_11,
                color = appColors.textSecondary
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(dimen_10)) {
            TwoColumnRow(
                left = {
                    QuickActionTile(
                        title = stringResource(R.string.home_add_crane),
                        subtitle = stringResource(R.string.home_add_crane_subtitle),
                        icon = R.drawable.add_ic,
                        accent = AmberPrimary,
                        modifier = it,
                        highlighted = true,
                        onClick = onAddCrane
                    )
                },
                right = {
                    QuickActionTile(
                        title = stringResource(R.string.tab_my_cranes),
                        subtitle = stringResource(R.string.home_my_cranes_subtitle),
                        icon = R.drawable.crane_ic,
                        accent = InfoBlue,
                        modifier = it,
                        onClick = { onNavigate(Dest.MyCranes.route) }
                    )
                }
            )
            TwoColumnRow(
                left = {
                    QuickActionTile(
                        title = stringResource(R.string.tab_jobs),
                        subtitle = stringResource(R.string.home_jobs_subtitle),
                        icon = R.drawable.sky_blue_my_job_ic,
                        accent = InfoBlue,
                        modifier = it,
                        onClick = { onNavigate(Dest.Jobs.route) }
                    )
                },
                right = {
                    QuickActionTile(
                        title = stringResource(R.string.home_earnings),
                        subtitle = stringResource(R.string.home_earnings_subtitle),
                        icon = R.drawable.earnings_ic,
                        accent = InfoBlue,
                        modifier = it,
                        onClick = { onNavigate(Dest.Earnings.route) }
                    )
                }
            )
        }

        // Fleet Overview: a plain heading with the 6 tiles under it, like Quick Actions
        Column {
            Textview(
                stringResource(R.string.home_fleet_overview),
                size = font_16,
                color = appColors.textPrimary,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(dimen_2))
            Textview(
                stringResource(R.string.home_fleet_overview_subtitle),
                size = font_11,
                color = appColors.textSecondary
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(dimen_10)) {
            TwoColumnRow(
                left = {
                    StatTile(
                        twoDigits(fleet.totalCranes),
                        stringResource(R.string.home_total_cranes),
                        R.drawable.crane_ic,
                        InfoBlue,
                        it
                    )
                },
                right = {
                    StatTile(
                        twoDigits(fleet.availableCranes),
                        stringResource(R.string.home_available_cranes),
                        R.drawable.crane_ic,
                        SuccessGreen,
                        it
                    )
                }
            )
            TwoColumnRow(
                left = {
                    StatTile(
                        twoDigits(fleet.busyCranes),
                        stringResource(R.string.home_busy_cranes),
                        R.drawable.crane_ic,
                        AmberPrimary,
                        it
                    )
                },
                right = {
                    StatTile(
                        twoDigits(fleet.pendingVerification),
                        stringResource(R.string.home_pending_verification),
                        R.drawable.doc_ic,
                        InfoBlue,
                        it
                    )
                }
            )
            StatTile(
                twoDigits(state.owner.todaysJobs),
                stringResource(R.string.home_todays_jobs),
                R.drawable.my_jobs_ic,
                AmberPrimary,
                Modifier.fillMaxWidth(),
                onClick = { onNavigate(Dest.Jobs.route) }
            )
        }
    }
    }
}

/** Crane requests near you as side-scrolling cards, then the jobs that need an operator, in the same card style */
@Composable
private fun OwnerActionSection(state: MainHomeUiState, onNavigate: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bold = androidx.compose.ui.text.font.FontWeight.Bold
    Column(verticalArrangement = Arrangement.spacedBy(dimen_10)) {
        if (state.owner.jobsNeedingOperator > 0) {
            val red = androidx.compose.ui.graphics.Color(0xFFEF4444)
            GlassCard(contentPadding = dimen_14, borderColor = red, onClick = { onNavigate(Dest.Jobs.route) }) {
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Textview(stringResource(R.string.rq_jobs_need_operator, state.owner.jobsNeedingOperator), size = font_15, color = appColors.textPrimary, fontWeight = bold)
                        Textview(stringResource(R.string.rq_jobs_need_operator_sub), size = font_12, color = appColors.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(dimen_10))
                    com.cranezo.ui.booking.components.BookingTag(stringResource(R.string.rq_assign_now), red)
                }
            }
        }
    }
}


@Preview(name = "Owner Home - Dark", showBackground = true, heightDp = 900)
@Composable
private fun OwnerHomeDarkPreview() {
    CranezoTheme(darkTheme = true) {
        ScreenBackground { OwnerHomeScreen(MainHomeUiState(userName = "Arun Kumar")) }
    }
}

@Preview(name = "Owner Home - Light", showBackground = true, heightDp = 900)
@Composable
private fun OwnerHomeLightPreview() {
    CranezoTheme(darkTheme = false) {
        ScreenBackground { OwnerHomeScreen(MainHomeUiState(userName = "Arun Kumar")) }
    }
}
