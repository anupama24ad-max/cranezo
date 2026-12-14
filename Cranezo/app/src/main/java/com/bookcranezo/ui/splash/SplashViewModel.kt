package com.bookcranezo.ui.splash

import android.app.Application
import com.bookcranezo.core.BaseViewModel
import com.bookcranezo.repository.Repository
import com.bookcranezo.utils.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    var app: Application,
    var sm: SessionManager,
    var repo: Repository
) : BaseViewModel(app) {
}