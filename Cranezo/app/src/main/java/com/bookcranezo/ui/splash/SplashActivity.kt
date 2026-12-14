package com.bookcranezo.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.bookcranezo.core.composecore.BaseVMComposeActivity
import com.bookcranezo.ui.chooselanguage.ChooseLanguageActivity
import com.bookcranezo.ui.chooselanguage.ChooseLanguageViewModel
import com.bookcranezo.ui.mainhome.MainHomeActivity
import com.bookcranezo.push.PushNotifications

import com.bookcranezo.utils.SessionManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class SplashActivity : BaseVMComposeActivity<SplashViewModel>(SplashViewModel::class.java) {
    /** The splash is white, so it needs the light theme (dark status bar icons) */
    override val forceDarkTheme: Boolean? = false

    @Composable
    override fun Content(vm: SplashViewModel) {
        return SplashScreen(vm)
    }

    @Inject
    lateinit var sm: SessionManager
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // 2) Keep the system splash until ViewModel reports it's ready
        splash.setKeepOnScreenCondition {
            // return true to keep splash; false to dismiss
            false
        }

        // 3) (Optional) Exit animation (runs when splash is about to go away)
        splash.setOnExitAnimationListener { provider ->
            // You can animate the splash icon if you like, then:
            provider.remove() // remove immediately when you’re done
        }
    }

    fun navigations() {
        // A signed-in user goes straight to the home, everyone else starts the onboarding flow
        if (!sm.isUserLoggedIn()) {
            startActivity(Intent(this, ChooseLanguageActivity::class.java))
            finish()
            return
        }
        // Opened by tapping a push while the app was closed: Home, then the push's own screen
        val target = intent?.extras?.let { PushNotifications.targetIntent(this, it, sm.getUserRole()) }
        if (target != null) startActivities(arrayOf(Intent(this, MainHomeActivity::class.java), target))
        else startActivity(Intent(this, MainHomeActivity::class.java))
        finish()
    }


}