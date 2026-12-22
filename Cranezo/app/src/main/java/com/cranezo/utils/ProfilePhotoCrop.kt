package com.cranezo.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Profile photos are shown in a circle, so the picture is cut to a centred square (and made 720 px at most,
 * which is also lighter to upload). Returns the new picture's Uri, or the original one if it cannot be read.
 */
suspend fun cropToSquare(context: Context, uriString: String): String = withContext(Dispatchers.IO) {
    runCatching {
        val uri = Uri.parse(uriString)
        val source = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@runCatching uriString
        // turn the picture the right way up first (camera photos carry a rotation tag)
        val rotation = context.contentResolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        val matrix = android.graphics.Matrix().apply { postRotate(rotation) }
        val side = minOf(source.width, source.height)
        val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side, matrix, true)
        val out = if (square.width > 720) Bitmap.createScaledBitmap(square, 720, 720, true) else square
        val file = File(context.cacheDir, "profile_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        Uri.fromFile(file).toString()
    }.getOrDefault(uriString)
}
