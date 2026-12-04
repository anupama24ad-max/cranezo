package com.cranezo.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cranezo.R
import com.cranezo.ui.theme.CranezoTheme
import kotlinx.coroutines.delay

/** The splash is dark only: it always shows the dark logo, whatever the app or phone theme is */
@Composable
fun SplashScreen(vm: SplashViewModel? = null) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        delay(2000)
        (context as? SplashActivity)?.navigations()
    }

    // Background, logo and caption are separate layers, so the logo and text stay sharp on every screen size
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.splash_bg),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Column(
            modifier = Modifier
                .align(BiasAlignment(0f, -0.1f))
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.cranezo_logo_full),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                contentScale = ContentScale.FillWidth
            )
            Text(
                text = stringResource(R.string.splash_tagline),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 28.dp)
            )
        }
    }
}

@Preview(name = "Splash", showBackground = true)
@Composable
fun SplashScreenPreview() {
    CranezoTheme(darkTheme = true) {
        SplashScreen()
    }
}
