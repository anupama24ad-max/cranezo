package com.bookcranezo.ui.components

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.bookcranezo.R

/** One image loader that can play the animation, shared by every loader on screen (it is decoded once) */
private object LoaderImageLoader {
    @Volatile private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader = instance ?: synchronized(this) {
        instance ?: ImageLoader.Builder(context.applicationContext)
            .components { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(ImageDecoderDecoder.Factory()) }
            .build()
            .also { instance = it }
    }
}

/**
 * The Cranezo logo animation (res/raw/cranezo_loader.webp), used instead of a spinner while a page loads.
 * Phones older than Android 9 cannot play animated WebP, so they show the still logo.
 * [height] is the height of the picture; its width is 2.5 times that.
 */
@Composable
fun CranezoLoader(modifier: Modifier = Modifier, height: Dp = 72.dp) {
    val context = LocalContext.current
    val loader = remember(context) { LoaderImageLoader.get(context) }
    val request = remember(context) {
        val picture = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) R.raw.cranezo_loader else R.drawable.cranezo_logo_full
        ImageRequest.Builder(context).data(picture).build()
    }
    AsyncImage(
        model = request,
        imageLoader = loader,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(width = height * 2.5f, height = height)
    )
}

/** A page-sized loader: the logo animation in the middle of the available space */
@Composable
fun CranezoLoaderPage(modifier: Modifier = Modifier.fillMaxSize(), height: Dp = 72.dp) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) { CranezoLoader(height = height) }
}
