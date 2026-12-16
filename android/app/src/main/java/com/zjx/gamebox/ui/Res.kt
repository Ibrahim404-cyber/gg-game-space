package com.zjx.gamebox.ui

import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap

/** Displays a bundled resource (the real APK assets: webp/png/jpg backgrounds, icons, buttons). */
@Composable
fun ResImage(
    id: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillBounds,
    description: String? = null,
) {
    val ctx = LocalContext.current
    val bmp = remember(id) { try { BitmapFactory.decodeResource(ctx.resources, id) } catch (t: Throwable) { null } }
    if (bmp != null) {
        Image(bmp.asImageBitmap(), description, modifier, contentScale = contentScale)
    }
}

/** Converts a Drawable (e.g. an installed app's icon) to a Compose ImageBitmap. */
fun Drawable.toImageBitmapOrNull(): ImageBitmap? = try {
    toBitmap().asImageBitmap()
} catch (t: Throwable) { null }
