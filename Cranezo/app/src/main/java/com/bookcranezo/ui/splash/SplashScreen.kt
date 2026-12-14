package com.bookcranezo.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bookcranezo.R
import com.bookcranezo.ui.theme.CranezoTheme
import kotlinx.coroutines.delay

/** The splash is always white with the logo in the centre, whatever the app or phone theme is */
@Composable
fun SplashScreen(vm: SplashViewModel? = null) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        delay(2000)
        (context as? SplashActivity)?.navigations()
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.cranezo_logo_full),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.padding(horizontal = 48.dp).widthIn(max = 360.dp).fillMaxWidth(),
            contentScale = ContentScale.FillWidth
        )
    }
}

@Preview(name = "Splash", showBackground = true)
@Composable
fun SplashScreenPreview() {
    CranezoTheme(darkTheme = false) {
        SplashScreen()
    }
}
