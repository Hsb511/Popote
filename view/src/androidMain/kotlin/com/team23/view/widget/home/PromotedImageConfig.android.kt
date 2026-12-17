package com.team23.view.widget.home

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import io.kamel.core.config.KamelConfig
import io.kamel.core.config.ResourceConfig
import io.kamel.core.config.takeFrom
import io.kamel.core.decoder.Decoder
import io.kamel.image.config.LocalKamelConfig
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.core.readBytes
import kotlin.math.roundToInt

@Composable
internal actual fun rememberPromotedImageConfig(): KamelConfig {
    val base = LocalKamelConfig.current
    val density = LocalDensity.current
    val width = with(density) { promotedCardWidth.roundToPx() }
    val height = with(density) { promotedCardHeight.roundToPx() }
    return remember(base, width, height) {
        KamelConfig {
            takeFrom(base)
            // Kamel keys bitmaps by URL. Keep thumbnails in their own cache, shared by the lanes.
            imageBitmapCacheSize = 16
            decoder(PromotedImageDecoder(width, height))
        }
    }
}

private class PromotedImageDecoder(private val width: Int, private val height: Int) : Decoder<ImageBitmap> {
    override val outputKClass = ImageBitmap::class

    override suspend fun decode(channel: ByteReadChannel, resourceConfig: ResourceConfig): ImageBitmap {
        val bytes = channel.readRemaining().readBytes()
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Invalid promoted recipe image" }

        // Keep enough pixels to cover the card after its center crop.
        val scale = maxOf(width.toDouble() / bounds.outWidth, height.toDouble() / bounds.outHeight)
            .coerceAtMost(1.0)
        val longestSide = maxOf(bounds.outWidth, bounds.outHeight)
        val options = BitmapFactory.Options().apply {
            inSampleSize = Integer.highestOneBit((1.0 / scale).toInt())
            inDensity = longestSide / inSampleSize
            inTargetDensity = (longestSide * scale).roundToInt()
        }
        val bitmap = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)) {
            "Could not decode promoted recipe image"
        }
        bitmap.prepareToDraw()
        return bitmap.asImageBitmap()
    }
}
