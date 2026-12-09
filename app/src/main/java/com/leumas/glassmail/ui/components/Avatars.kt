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

private val logoColorCache = ConcurrentHashMap<String, Int>()

/**
 * The logo's own brand colour (e.g. Amazon orange, Spotify green), sampled from the image once and
 * remembered for the session. Null until it's known, or when the logo has no strong colour.
 */
@Composable
fun rememberLogoAccent(url: String?): Color? {
    val context = LocalContext.current
    var color by remember(url) {
        mutableStateOf(url?.let { logoColorCache[it] }?.takeIf { it != 0 }?.let { Color(it) })
    }
    LaunchedEffect(url) {
        if (url == null || logoColorCache.containsKey(url)) return@LaunchedEffect
        val argb = runCatching {
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .size(64)
                .build()
            val drawable = context.imageLoader.execute(request).drawable ?: return@runCatching 0
            withContext(Dispatchers.Default) {
                val bmp = drawable.toBitmap(48, 48)
                val pixels = IntArray(bmp.width * bmp.height)
                bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                LogoColor.dominant(pixels)
            }
        }.getOrDefault(0)
        logoColorCache[url] = argb
        if (argb != 0) color = Color(argb)
    }
    return color
}

/** The sender's logo URL: instantly if cached, otherwise looked up in the background. */
@Composable
fun rememberSenderLogo(senderEmail: String): String? {
    var url by remember(senderEmail) { mutableStateOf(SenderLogoLookup.cachedLogoForEmail(senderEmail)) }
    LaunchedEffect(senderEmail) {
        if (url == null) url = SenderLogoLookup.logoForEmail(senderEmail)
    }
    return url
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
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFFF4F7FA))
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

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.2f))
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
