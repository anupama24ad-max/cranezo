package com.bookcranezo.core.composecore

import androidx.compose.ui.res.stringResource
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.padding
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Transparent
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.bookcranezo.R
import com.bookcranezo.core.BaseViewModel
import com.bookcranezo.core.NetworkState
import com.bookcranezo.interfaces.BannerEvent
import com.bookcranezo.push.JobAlertHost
import com.bookcranezo.ui.components.TopBannerHost
import com.bookcranezo.ui.components.dialogUtils.SessionExpiredDialog
import com.bookcranezo.ui.components.rememberTopBannerHostState
import com.bookcranezo.ui.theme.AppThemeMode
import com.bookcranezo.ui.theme.AppThemeState
import com.bookcranezo.ui.theme.CranezoTheme
import com.bookcranezo.ui.theme.isDarkTheme
import com.bookcranezo.ui.theme.themeColor
import com.bookcranezo.ui.theme.themePainter
import com.bookcranezo.ui.theme.themeValue
import com.bookcranezo.utils.SessionManager
import com.bookcranezo.utils.networkCheck.NetNoticeEvent
import com.bookcranezo.utils.networkCheck.NetNoticeHost
import com.bookcranezo.utils.networkCheck.rememberNetNoticeHostState
import com.bookcranezo.utils.objects.SessionManagerEvent


abstract class BaseVMComposeActivity<VM : BaseViewModel>(
    private val vmClass: Class<VM>
) : BaseComposeActivity() {

    lateinit var viewModel: VM

    /**
     * Override this in any activity if you want to force light or dark mode.
     * - `null` = Follow user/system settings from AppThemeState (Default).
     * - `true` = Force Dark Mode.
     * - `false` = Force Light Mode.
     */
    protected open val forceDarkTheme: Boolean? = null

    @Composable
    abstract fun Content(vm: VM)

    /**
     * Helper to check if the current screen is rendering in Dark Mode.
     */
    val isDarkTheme: Boolean
        @Composable
        get() = forceDarkTheme ?: isDarkTheme()

    /**
     * Common helper to select a color dynamically based on phone setting.
     */
    @Composable
    fun themeColor(light: Color, dark: Color): Color =
        if (isDarkTheme) dark else light

    /**
     * Common helper to select an image/icon Painter dynamically based on phone setting.
     */
    @Composable
    fun themePainter(@DrawableRes lightResId: Int, @DrawableRes darkResId: Int): Painter =
        painterResource(id = if (isDarkTheme) darkResId else lightResId)

    /**
     * Common helper to select an image/icon Drawable resource ID based on phone setting.
     */
    @Composable
    fun themeDrawable(@DrawableRes lightResId: Int, @DrawableRes darkResId: Int): Int =
        if (isDarkTheme) darkResId else lightResId

    /**
     * Common helper to select any value (Dp, text string, alpha, etc.) based on phone setting.
     */
    @Composable
    fun <T> themeValue(light: T, dark: T): T =
        if (isDarkTheme) dark else light

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[vmClass]
        AppThemeState.init(applicationContext)

        setContent {
            val appThemeMode by AppThemeState.currentThemeMode
            val systemDark = isSystemInDarkTheme()
            val isDark = forceDarkTheme ?: when (appThemeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> systemDark
            }

            // Dynamically adjust status bar and navigation bar icon colors to match theme
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: this@BaseVMComposeActivity.window
                    WindowCompat.getInsetsController(window, view).apply {
                        // Light mode needs dark icons (isAppearanceLightStatusBars = true)
                        // Dark mode needs light icons (isAppearanceLightStatusBars = false)
                        // a navy header behind the status bar needs light icons in both themes
                        isAppearanceLightStatusBars = !isDark && !HeroStatusBar.isShown
                        isAppearanceLightNavigationBars = !isDark
                    }
                }
            }

            val dialogState by SessionManagerEvent.dialogState  // this is MutableState<Pair<Boolean,String>>
            val showSessionDialog = dialogState.first

            CranezoTheme(darkTheme = isDark) {
                val isLoading by viewModel.isLoading.observeAsState(false)
                val netState by viewModel.networkAlerts
                    .collectAsState(initial = NetworkState.GoodConnection)
                val isUiBlocked by viewModel.isUiBlocked.observeAsState(false)

                // Close-now / reopen-on-next-emission behavior:
                var snoozed by remember { mutableStateOf(false) }
                LaunchedEffect(netState) { snoozed = false } // re-enable dialog on the next result

                // only a real "no internet" shows the card; Android's slow / not-validated hints were false alarms
                val showDialog = !snoozed && netState is NetworkState.NoConnection
                // ---- Banner host (shared) ----
                val bannerHost = rememberTopBannerHostState()
                LaunchedEffect(Unit) {
                    viewModel.bannerEvents.collect { ev ->
                        when (ev) {
                            is BannerEvent.Show -> bannerHost.show(
                                ev.message,
                                ev.status,
                                ev.autoHideMs
                            )

                            BannerEvent.Dismiss -> bannerHost.dismiss()
                        }
                    }
                }
                // messages from screens without a view model (they used to be Android toasts)
                LaunchedEffect(Unit) {
                    com.bookcranezo.ui.components.AppMessages.events.collect { m ->
                        launch { bannerHost.show(m.message, m.status, 2500L) }
                    }
                }

                val netNoticeHost = rememberNetNoticeHostState()

                LaunchedEffect(Unit) {
                    viewModel.netNoticeEvents.collect { ev ->
                        when (ev) {
                            is NetNoticeEvent.Show -> netNoticeHost.show(ev.notice)
                            is NetNoticeEvent.Dismiss -> netNoticeHost.dismiss()
                        }
                    }
                }

                // Root Surface automatically applies background & onBackground text colors
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    Box(
                        Modifier.fillMaxSize()
//                        .statusBarsPadding()
//                        .navigationBarsPadding()
                    ) {
                        // Tablets: the screens are designed for a phone, so they sit in a centred column
                        // instead of stretching across the whole width. Phones are narrower than this and fill it.
                        Box(
                            Modifier.fillMaxSize().background(com.bookcranezo.ui.theme.appColors.bgBase),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                                Content(viewModel)
                            }
                        }
                        if (isLoading) LoadingOverlay()

                        // No internet / slow internet: a small card at the bottom of the page, not a popup
                        if (showDialog) {
                            com.bookcranezo.ui.components.InlineConfirm(
                                message = stringResource(
                                    if (netState is NetworkState.NoConnection) R.string.net_disconnected_message
                                    else R.string.net_slow_message
                                ),
                                confirmText = stringResource(R.string.common_retry),
                                danger = false,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                onConfirm = {
                                    // Retry: close now, then start a fresh check; if still poor, the card comes back
                                    snoozed = true
                                    viewModel.cancelNetworkRequest = false
                                    viewModel.validateNetwork(onNetworkConnected = null)
                                },
                                onCancel = {
                                    // Cancel: close now and stop checks
                                    snoozed = true
                                    viewModel.cancelNetworkRequest = true
                                }
                            )
                        }

                        // Transparent blocking overlay when UI is blocked
                        if (isUiBlocked) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Transparent) // semi-transparent overlay
                                    .pointerInput(Unit) {} // absorbs clicks & touches
                            )
                        }
                        // ---- One message bar for all screens, near the bottom ----
                        TopBannerHost(
                            hostState = bannerHost,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                        NetNoticeHost(
                            hostState = netNoticeHost,
                            modifier = Modifier.align(Alignment.TopCenter),
                            onDismiss = { viewModel.onUserDismissNetNotice() }
                        )
                        // job updates (crane arrived, completion code, ...) as a bottom sheet over this screen
                        JobAlertHost()
                        // force update: a dialog that cannot be closed when this version is too old
                        com.bookcranezo.update.UpdateHost()
                    }
                }
            }

            // The session really ended (the token could not be renewed, or the account was blocked):
            // say why, then sign out and open the sign-in flow. Before, this dialog drew nothing and the
            // app stayed on a screen where every call failed.
            if (showSessionDialog) {
                val reason = dialogState.second.takeIf { it.isNotBlank() && it != "Some Exception Occurred" }
                val signOut = {
                    SessionManagerEvent.hide()
                    SessionManager(applicationContext).clearSession()
                    startActivity(
                        Intent(this@BaseVMComposeActivity, com.bookcranezo.ui.splash.SplashActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                    )
                    finish()
                }
                CranezoTheme(darkTheme = isDark) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = {},
                        confirmButton = {
                            androidx.compose.material3.TextButton(onClick = signOut) {
                                androidx.compose.material3.Text(stringResource(R.string.session_sign_in_again))
                            }
                        },
                        title = { androidx.compose.material3.Text(stringResource(R.string.session_ended_title)) },
                        text = { androidx.compose.material3.Text(reason ?: stringResource(R.string.session_logged_out_elsewhere)) }
                    )
                }
            }


        }

    }
}

@Composable
fun LoadingOverlay() {
    val context = LocalContext.current

    Box(
        Modifier
            .fillMaxSize()
            .background(Transparent)
            .clickable(false) {

            }, contentAlignment = Alignment.Center
    ) {
        // the Cranezo logo animation, small, on a soft card so it reads on any screen
        Box(
            modifier = Modifier
                .shadow(8.dp, androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                .background(com.bookcranezo.ui.theme.appColors.bgBase.copy(alpha = 0.92f))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            com.bookcranezo.ui.components.CranezoLoader(height = 64.dp)
        }
    }
}



/**
 * Tracks whether a navy header is drawn behind the status bar. While it is, the status bar keeps
 * light icons even in light mode. A count is used so two screens during a transition do not clash.
 */
object HeroStatusBar {
    private var count by androidx.compose.runtime.mutableIntStateOf(0)
    val isShown: Boolean get() = count > 0
    fun show() { count++ }
    fun hide() { if (count > 0) count-- }
}
