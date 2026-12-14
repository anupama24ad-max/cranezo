package com.cranezo.ui.common

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.cranezo.repository.Repository
import com.cranezo.utils.SessionManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** The repository and session for a small self-contained block that has no ViewModel of its own. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppDeps {
    fun repository(): Repository
    fun session(): SessionManager
}

@Composable
fun rememberAppDeps(): AppDeps {
    val context: Context = LocalContext.current.applicationContext
    return remember { EntryPointAccessors.fromApplication(context, AppDeps::class.java) }
}
