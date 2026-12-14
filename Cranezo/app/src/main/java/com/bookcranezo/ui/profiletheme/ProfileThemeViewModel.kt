package com.bookcranezo.ui.profiletheme

import android.app.Application
import androidx.compose.runtime.State
import com.bookcranezo.core.BaseViewModel
import com.bookcranezo.repository.Repository
import com.bookcranezo.ui.theme.AppThemeMode
import com.bookcranezo.ui.theme.AppThemeState
import com.bookcranezo.utils.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ProfileThemeViewModel @Inject constructor(
    var app: Application,
    var sm: SessionManager,
    var repo: Repository
) : BaseViewModel(app) {

    val selectedTheme: State<AppThemeMode> = AppThemeState.currentThemeMode

    fun onThemeSelected(mode: AppThemeMode) {
        AppThemeState.setThemeMode(mode, app)
    }
}