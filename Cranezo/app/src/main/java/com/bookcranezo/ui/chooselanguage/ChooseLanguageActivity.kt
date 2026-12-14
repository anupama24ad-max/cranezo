package com.bookcranezo.ui.chooselanguage

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.bookcranezo.core.composecore.BaseVMComposeActivity
import com.bookcranezo.ui.chooselanguage.model.ChooseLanguageEffect
import com.bookcranezo.ui.login.LoginActivity
import com.bookcranezo.utils.SessionManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class ChooseLanguageActivity : BaseVMComposeActivity<ChooseLanguageViewModel>(ChooseLanguageViewModel::class.java) {
    /** Sign-in and sign-up screens are always dark, whatever the app theme is (also after logout) */
    override val forceDarkTheme: Boolean? = true


    @Inject
    lateinit var sm: SessionManager

    @Composable
    override fun Content(vm: ChooseLanguageViewModel) {
        LaunchedEffect(Unit) {
            vm.effect.collect { effect ->
                when (effect) {
                    ChooseLanguageEffect.ApplyLanguage -> recreate()

                    ChooseLanguageEffect.NavigateToLogin ->
                        startActivity(Intent(this@ChooseLanguageActivity, LoginActivity::class.java))
                }
            }
        }

        ChooseLanguageScreen(vm = vm)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initUi()
    }

    private fun initUi() {
    }
}
