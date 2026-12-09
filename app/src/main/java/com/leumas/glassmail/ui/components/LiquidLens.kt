package com.leumas.glassmail.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

/** Height of the bar's item track; the lens is taller so it bulges past the bar like a drop of glass. */
internal val NavTrackHeight = 52.dp
internal val NavBarPadding = 6.dp
private val LensExtraWidth = 16.dp
private val LensExtraHeight = 22.dp

private val RainbowFringe = listOf(
    Color(0xFFFF5F7E), Color(0xFFFFC65C), Color(0xFF7CF5A0),
    Color(0xFF5CD6FF), Color(0xFF9C7CFF), Color(0xFFFF7CE0), Color(0xFFFF5F7E)
)

/**
 * AGSL for a convex glass pill. Each pixel looks up the content at a point pushed towards the middle,
 * by an amount that grows sharply near the rim (like the thick edge of a lens), so whatever sits under the
 * rim squeezes and bends. Red, green and blue bend by slightly different amounts (dispersion), giving a
 * coloured fringe only where the edge crosses an icon or label, and the rim catches a little light.
 */
internal const val LENS_SHADER_SRC = """
uniform shader content;
uniform float2 size;
uniform float refraction;
uniform float dispersion;
uniform float rimLight;

half4 main(float2 p) {
    float2 c = size * 0.5;
    float r = min(c.x, c.y);
    float2 q = abs(p - c) - (c - float2(r));
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    float depth = clamp(-d / r, 0.0, 1.0);
    float2 n;
    if (q.x > 0.0 && q.y > 0.0) {
        n = normalize(max(q, 0.0)) * sign(p - c);
    } else if (q.x > q.y) {
        n = float2(sign(p.x - c.x), 0.0);
    } else {
        n = float2(0.0, sign(p.y - c.y));
    }
    float edge = 1.0 - depth;
    float2 off = -n * (pow(edge, 4.0) * refraction);
    half4 g = content.eval(p + off);
    half4 rr = content.eval(p + off * (1.0 + dispersion));
    half4 bb = content.eval(p + off * (1.0 - dispersion));
    half4 col = half4(rr.r, g.g, bb.b, g.a);
    col.rgb += half3(rimLight * pow(edge, 5.0)) * col.a;
    return col;
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class LensRefraction {
    private val shader = RuntimeShader(LENS_SHADER_SRC)

    fun effect(w: Float, h: Float, refraction: Float, dispersion: Float, rimLight: Float): RenderEffect {
        shader.setFloatUniform("size", w, h)
        shader.setFloatUniform("refraction", refraction)
        shader.setFloatUniform("dispersion", dispersion)
        shader.setFloatUniform("rimLight", rimLight)
        return RenderEffect.createRuntimeShaderEffect(shader, "content")
    }
}

/**
 * The "Liquid lens" selection bubble: a raised drop of glass over the selected tab.
 *
 *  - Magnifies what's under it ([content] is the same item row, drawn again scaled up and clipped to the lens).
 *  - Refracts: on Android 13+ a shader bends the content near the rim and splits it into a faint rainbow
 *    where the edge crosses an icon, so the glass visibly warps whatever it slides over.
 *  - Behaves like liquid: it stretches in the direction it's moving, squashes and wobbles as it stops,
 *    and swells while your finger is on it.
 */
@Composable
internal fun LiquidLens(
    indicatorX: Float,
    slotWidthPx: Float,
    trackWidthPx: Int,
    isScrubbing: Boolean,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val palette = LocalGlassPalette.current
    val shade = palette.shadeStrength
    val lensColors = listOf(Color(0xFF22374A), Color(0xFF122130), Color(0xFF1A2C3C)).map { palette.surface(it) }
    val rim = palette.rim
    val magnification by animateFloatAsState(
        targetValue = if (isScrubbing) 1.32f else 1.18f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "lens_magnification"
    )
    val swell by animateFloatAsState(
        targetValue = if (isScrubbing) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
        label = "lens_swell"
    )
    val bendDp by animateFloatAsState(
        targetValue = if (isScrubbing) 14f else 10f,
        animationSpec = spring(dampingRatio = 0.6f),
        label = "lens_bend"
    )

    // ---- Jelly: a damped spring driven by how fast the lens is moving. Sleeps while the lens is still. ----
    val latestX by rememberUpdatedState(indicatorX)
    var jelly by remember { mutableFloatStateOf(0f) } // >0 stretched, <0 squashed (the wobble as it stops)
    var lean by remember { mutableFloatStateOf(0f) }  // direction of travel
    LaunchedEffect(Unit) {
        val fullStretchSpeed = with(density) { 900.dp.toPx() }
        var prevX = latestX
        var s = 0f
        var sv = 0f
        var vel = 0f
        while (true) {
            snapshotFlow { latestX }.first { it != prevX }
            var prevT = -1L
            while (true) {
                val t = withFrameNanos { it }
                val x = latestX
                if (prevT > 0) {
                    val dt = ((t - prevT) / 1e9f).coerceIn(0.001f, 0.05f)
                    vel += ((x - prevX) / dt - vel) * 0.45f
                    val target = min(abs(vel) / fullStretchSpeed, 0.55f)
                    sv += (380f * (target - s) - 10f * sv) * dt
                    s += sv * dt
                    jelly = s
                    if (abs(vel) > 1f) lean = sign(vel)
                    if (abs(s) < 0.003f && abs(sv) < 0.02f && abs(vel) < 2f) {
                        s = 0f
                        sv = 0f
                        vel = 0f
                        jelly = 0f
                        prevX = x
                        break
                    }
                }
                prevX = x
                prevT = t
            }
        }
    }

    with(density) {
        val trackH = NavTrackHeight.toPx()
        val lensW = slotWidthPx + LensExtraWidth.toPx()
        val lensH = trackH + LensExtraHeight.toPx()
        val pad = NavBarPadding.toPx()
        val lensLeftInTrack = indicatorX - (lensW - slotWidthPx) / 2f
        val lensTopInTrack = (trackH - lensH) / 2f
        val shape = RoundedCornerShape(50)
        val pivotX = if (trackWidthPx > 0) (indicatorX + slotWidthPx / 2f) / trackWidthPx else 0.5f
        // If the device's shader compiler ever rejects the shader, fall back to the plain lens rather than crash.
        val refraction = remember {
            if (Build.VERSION.SDK_INT >= 33) runCatching { LensRefraction() }.getOrNull() else null
        }
        val bendPx = (bendDp + 10f * abs(jelly)).dp.toPx()

        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = pad + lensLeftInTrack - lean * jelly * 6.dp.toPx()
                    translationY = pad + lensTopInTrack
                    scaleX = swell * (1f + 0.32f * jelly)
                    scaleY = swell * (1f - 0.2f * jelly)
                }
                .size(lensW.toDp(), lensH.toDp())
                .shadow((8 + 6 * shade).dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .graphicsLayer {
                    if (refraction != null && Build.VERSION.SDK_INT >= 33) {
                        renderEffect = runCatching {
                            refraction
                                .effect(size.width, size.height, bendPx, dispersion = 0.12f, rimLight = 0.16f)
                                .asComposeRenderEffect()
                        }.getOrNull()
                    }
                }
                .clip(shape)
                .background(Brush.verticalGradient(lensColors))
                .drawWithContent {
                    drawContent()
                    drawLensOptics(this.size, shade, rim, fakeFringe = refraction == null)
                }
        ) {
            // The same items as the bar, lined up with the bar and scaled up around the lens centre.
            Box(
                modifier = Modifier
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .requiredSize(trackWidthPx.toDp(), NavTrackHeight)
                    .graphicsLayer {
                        translationX = -lensLeftInTrack
                        translationY = -lensTopInTrack
                        transformOrigin = TransformOrigin(pivotX.coerceIn(0f, 1f), 0.5f)
                        scaleX = magnification
                        scaleY = magnification
                    }
            ) {
                content()
            }
        }
    }
}

private fun ContentDrawScope.drawLensOptics(size: Size, shade: Float, rim: Color, fakeFringe: Boolean) {
    val r = size.height / 2f
    val px = 1.dp.toPx()

    // Thickness: the glass darkens towards its top and bottom edge.
    drawRoundRect(
        brush = Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.22f * shade),
            0.25f to Color.Transparent,
            0.75f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.26f * shade)
        ),
        cornerRadius = CornerRadius(r)
    )
    // Older Android can't run the refraction shader: hint at the fringe with a soft rainbow stroke.
    if (fakeFringe) {
        val inset = 2.2f * px
        drawRoundRect(
            brush = Brush.sweepGradient(RainbowFringe, center = Offset(size.width / 2f, size.height / 2f)),
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            cornerRadius = CornerRadius(r - inset),
            style = Stroke(width = 2f * px),
            alpha = 0.3f
        )
    }
    // Rim: bright along the top where it catches light, fainter underneath.
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(rim.copy(alpha = 0.8f), rim.copy(alpha = 0.12f), rim.copy(alpha = 0.35f))
        ),
        topLeft = Offset(px / 2f, px / 2f),
        size = Size(size.width - px, size.height - px),
        cornerRadius = CornerRadius(r),
        style = Stroke(width = 1.2f * px)
    )
    // Specular glint at the top, and a soft caustic at the bottom like light focused through a drop.
    drawOval(
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
            startY = size.height * 0.06f,
            endY = size.height * 0.3f
        ),
        topLeft = Offset(size.width * 0.18f, size.height * 0.06f),
        size = Size(size.width * 0.64f, size.height * 0.22f)
    )
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
            center = Offset(size.width / 2f, size.height * 0.92f),
            radius = size.width * 0.38f
        ),
        topLeft = Offset(size.width * 0.12f, size.height * 0.72f),
        size = Size(size.width * 0.76f, size.height * 0.3f)
    )
}
