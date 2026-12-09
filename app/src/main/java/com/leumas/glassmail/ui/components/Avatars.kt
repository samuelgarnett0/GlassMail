package com.leumas.glassmail.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.Image
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.leumas.glassmail.domain.LogoColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import com.leumas.glassmail.data.remote.SenderLogoLookup
import com.leumas.glassmail.model.ConnectedAccount
import java.io.File

/** Colours sampled from a logo: its brand colour, and its background if it's a filled square (else null). */
data class LogoInfo(
    val accent: Color?,
    val squareBackground: Color?,
    /** The logo with its tile cut away (for the faded watermark), when it has a tile background. */
    val cutout: ImageBitmap? = null
)

private val logoInfoCache = ConcurrentHashMap<String, LogoInfo>()

/** Samples a logo once per session (off the main thread) for its brand colour and square background. */
@Composable
fun rememberLogoInfo(url: String?): LogoInfo? {
    val context = LocalContext.current
    var info by remember(url) { mutableStateOf(url?.let { logoInfoCache[it] }) }
    LaunchedEffect(url) {
        if (url == null || logoInfoCache.containsKey(url)) return@LaunchedEffect
        val result = runCatching {
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .size(160)
                .build()
            val drawable = context.imageLoader.execute(request).drawable ?: return@runCatching LogoInfo(null, null)
            withContext(Dispatchers.Default) {
                val bmp = drawable.toBitmap(48, 48)
                val pixels = IntArray(bmp.width * bmp.height)
                bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                val accent = LogoColor.dominant(pixels)
                val square = LogoColor.squareBackground(pixels, bmp.width, bmp.height)
                val cutout = if (square != 0) {
                    val big = drawable.toBitmap(160, 160, android.graphics.Bitmap.Config.ARGB_8888)
                    val bigPx = IntArray(160 * 160)
                    big.getPixels(bigPx, 0, 160, 0, 0, 160, 160)
                    val cut = LogoColor.removeBackground(bigPx, 160, 160, square)
                    android.graphics.Bitmap.createBitmap(cut, 160, 160, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
                } else null
                LogoInfo(
                    accent = accent.takeIf { it != 0 }?.let { Color(it) },
                    squareBackground = square.takeIf { it != 0 }?.let { Color(it) },
                    cutout = cutout
                )
            }
        }.getOrDefault(LogoInfo(null, null))
        logoInfoCache[url] = result
        info = result
    }
    return info
}

/** The logo's own brand colour (e.g. Amazon orange), or null until known / when it has no strong colour. */
@Composable
fun rememberLogoAccent(url: String?): Color? = rememberLogoInfo(url)?.accent

/** The sender's logo URL: instantly if cached, otherwise looked up in the background. */
@Composable
fun rememberSenderLogo(senderEmail: String): String? {
    var url by remember(senderEmail) { mutableStateOf(SenderLogoLookup.cachedLogoForEmail(senderEmail)) }
    LaunchedEffect(senderEmail) {
        if (url == null) url = SenderLogoLookup.logoForEmail(senderEmail)
    }
    return url
}

/**
 * The logo for a faded watermark: with any white or coloured tile cut away so it never shows as a box.
 * Falls back to the plain logo while sampling or when the logo has no tile.
 */
@Composable
fun LogoWatermarkImage(url: String, modifier: Modifier = Modifier, onError: () -> Unit = {}) {
    val cutout = rememberLogoInfo(url)?.cutout
    if (cutout != null) {
        Image(bitmap = cutout, contentDescription = null, contentScale = ContentScale.Fit, modifier = modifier)
    } else {
        SenderLogoImage(url = url, modifier = modifier, onError = onError)
    }
}

@Composable
fun SenderLogoImage(url: String, modifier: Modifier = Modifier, onError: () -> Unit = {}) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        onError = { onError() },
        modifier = modifier
    )
}

/**
 * Round sender avatar. Logos sit on a light disc (most brand marks are dark-on-transparent and would
 * disappear on the dark glass); without a logo it falls back to the brand-coloured initials badge.
 */
@Composable
fun SenderAvatar(
    logoUrl: String?,
    badge: String,
    brandColor: Color,
    size: Dp,
    onLogoError: () -> Unit = {}
) {
    if (logoUrl != null) {
        // Square logos (a coloured tile) get their own background colour so the circle looks filled.
        val squareBg = rememberLogoInfo(logoUrl)?.squareBackground
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(squareBg ?: Color(0xFFF4F7FA))
                .border(1.dp, brandColor.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            SenderLogoImage(
                url = logoUrl,
                onError = onLogoError,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.16f)
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(brandColor.copy(alpha = 0.2f))
                .border(1.dp, brandColor.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badge,
                color = brandColor,
                fontSize = (size.value * 0.34f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * The signed-in user's own picture: a photo they picked, else their Gravatar, else initials.
 *
 * Note: Gmail profile photos can't be read over IMAP with an app password — Google only exposes them
 * through Google Sign-In (OAuth + People API). So we use the best sources that work without that.
 */
@Composable
fun AccountAvatar(
    account: ConnectedAccount?,
    accentColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val photo = account?.avatarPath?.let { File(it) }?.takeIf { it.exists() }
    var gravatarFailed by remember(account?.email) { mutableStateOf(false) }
    val initials = account?.initials ?: "GM"
    // Solid, not see-through: the picture sits over the account name pill.
    val palette = LocalGlassPalette.current
    val solidBase = if (palette.isLight) Color.White else Color(0xFF0E1822)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.22f).compositeOver(solidBase))
            .border(1.dp, accentColor.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = accentColor,
            fontSize = (size.value * 0.36f).sp,
            fontWeight = FontWeight.Black
        )
        when {
            photo != null -> AsyncImage(
                model = photo,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
            account != null && !gravatarFailed -> AsyncImage(
                model = SenderLogoLookup.gravatarUrl(account.email, sizePx = 160),
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                onError = { gravatarFailed = true },
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        }
    }
}
