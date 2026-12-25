package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PortalUrls
import com.example.ui.dashboard.DashBgCream
import com.example.ui.dashboard.DashBhagwa
import com.example.ui.dashboard.DashDarkBhagwa
import com.example.ui.dashboard.DashGold
import com.example.ui.dashboard.DashInkDark
import com.example.ui.dashboard.DashInkMuted
import com.example.ui.dashboard.DashSindoori
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class AccountSwitchUiPayload(
    val fromName: String,
    val fromHandle: String,
    val fromPhotoUrl: String,
    val toName: String,
    val toHandle: String,
    val toPhotoUrl: String,
    val statusText: String = "सेशन और वॉलेट सुरक्षित रूप से जोड़े जा रहे हैं..."
)

private val SwitchActiveGreen = Color(0xFF16A34A)
private val SwitchGoldBright = Color(0xFFF59E0B)
private val SwitchCardWhite = Color(0xFFFFFDF8)

/**
 * Full-screen sacred transition overlay shown when switching between two accounts.
 * Displays the source profile photo, a spinning golden Dharma Chakra / progress ring
 * in the center, and the target profile photo glowing into focus.
 */
@Composable
fun AccountSwitchOverlay(
    payload: AccountSwitchUiPayload,
    isHindi: Boolean = true,
    modifier: Modifier = Modifier
) {
    var animStarted by remember(payload.toHandle) { mutableStateOf(false) }
    LaunchedEffect(payload.toHandle) {
        animStarted = true
    }

    val fromScale by animateFloatAsState(
        targetValue = if (animStarted) 0.88f else 1f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "from_avatar_scale"
    )
    val fromAlpha by animateFloatAsState(
        targetValue = if (animStarted) 0.68f else 1f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "from_avatar_alpha"
    )
    val toScale by animateFloatAsState(
        targetValue = if (animStarted) 1.08f else 0.84f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "to_avatar_scale"
    )
    val toAlpha by animateFloatAsState(
        targetValue = if (animStarted) 1f else 0.62f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "to_avatar_alpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "switch_chakra_transition")
    val chakraRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chakra_rotation"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chakra_pulse"
    )
    val beadProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bead_progress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xE82A1006),
                        Color(0xEE3E1808),
                        Color(0xE8240D05)
                    )
                )
            )
            .testTag("account_switch_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SwitchCardWhite,
            shadowElevation = 20.dp,
            border = BorderStroke(
                width = 1.8.dp,
                brush = Brush.horizontalGradient(listOf(DashSindoori, DashGold, DashBhagwa))
            ),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(SwitchCardWhite, DashBgCream)
                        )
                    )
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isHindi) "॥ श्री सनातनम् ॥" else "Shri Sanatanam",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = DashSindoori
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isHindi) "खाता बदला जा रहा है..." else "Switching Account...",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = DashInkDark
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Source Photo -> Spinning Golden Dharma Chakra -> Target Photo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // FROM account
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .scale(fromScale)
                            .alpha(fromAlpha)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .border(2.dp, DashGold.copy(alpha = 0.7f), CircleShape)
                                .background(Color.White)
                                .padding(2.dp)
                        ) {
                            RemoteCircleImage(
                                url = payload.fromPhotoUrl.ifBlank { PortalUrls.FALLBACK_LOGO },
                                contentDescription = payload.fromName,
                                fallbackRes = R.drawable.shri_sanatanam_logo,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = payload.fromName.ifBlank { payload.fromHandle },
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = DashInkMuted
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (payload.fromHandle.isNotBlank()) {
                            Text(
                                text = "@${payload.fromHandle.trimStart('@')}",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 10.sp,
                                    color = DashInkMuted.copy(alpha = 0.8f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // CENTER: Spinning Golden Dharma Chakra + sweeping arc
                    Box(
                        modifier = Modifier.size(84.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val center = Offset(w / 2f, h / 2f)
                            val outerRadius = minOf(w, h) * 0.42f
                            val midRadius = outerRadius * 0.74f

                            // Flowing horizontal glow beads left -> right behind chakra
                            val trackY = center.y
                            for (i in 0..2) {
                                val t = (beadProgress + i * 0.33f) % 1f
                                val x = w * 0.04f + t * (w * 0.92f)
                                val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f) * 0.55f
                                drawCircle(
                                    color = SwitchGoldBright.copy(alpha = alpha),
                                    radius = 3.dp.toPx(),
                                    center = Offset(x, trackY)
                                )
                            }

                            // Soft radiant golden backdrop ring
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        SwitchGoldBright.copy(alpha = 0.24f),
                                        DashBhagwa.copy(alpha = 0.08f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = outerRadius * 1.25f * pulse
                                ),
                                radius = outerRadius * 1.2f,
                                center = center
                            )

                            // Outer sweeping progress arc
                            drawArc(
                                color = DashGold.copy(alpha = 0.28f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                                size = Size(outerRadius * 2, outerRadius * 2),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(DashSindoori, SwitchGoldBright, DashBhagwa, DashGold)
                                ),
                                startAngle = chakraRotation,
                                sweepAngle = 165f,
                                useCenter = false,
                                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                                size = Size(outerRadius * 2, outerRadius * 2),
                                style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Rotating 12-spoke Dharma Chakra
                            rotate(degrees = chakraRotation, pivot = center) {
                                drawCircle(
                                    color = DashDarkBhagwa,
                                    radius = midRadius,
                                    center = center,
                                    style = Stroke(width = 1.8.dp.toPx())
                                )
                                val spokes = 12
                                for (i in 0 until spokes) {
                                    val rad = Math.toRadians((i * (360.0 / spokes)))
                                    val sx = center.x + (midRadius * 0.24f * cos(rad)).toFloat()
                                    val sy = center.y + (midRadius * 0.24f * sin(rad)).toFloat()
                                    val ex = center.x + (midRadius * cos(rad)).toFloat()
                                    val ey = center.y + (midRadius * sin(rad)).toFloat()
                                    drawLine(
                                        color = if (i % 2 == 0) DashBhagwa else DashGold,
                                        start = Offset(sx, sy),
                                        end = Offset(ex, ey),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    val tipX = center.x + ((midRadius + 3.dp.toPx()) * cos(rad)).toFloat()
                                    val tipY = center.y + ((midRadius + 3.dp.toPx()) * sin(rad)).toFloat()
                                    drawCircle(
                                        color = DashSindoori,
                                        radius = 1.8.dp.toPx(),
                                        center = Offset(tipX, tipY)
                                    )
                                }
                                // Hub core
                                drawCircle(
                                    color = DashSindoori,
                                    radius = 5.5.dp.toPx(),
                                    center = center
                                )
                                drawCircle(
                                    color = DashGold,
                                    radius = 2.5.dp.toPx(),
                                    center = center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // TO account
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .scale(toScale)
                            .alpha(toAlpha)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .shadow(8.dp, CircleShape)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(SwitchActiveGreen, DashGold, DashBhagwa)
                                    )
                                )
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        ) {
                            RemoteCircleImage(
                                url = payload.toPhotoUrl.ifBlank { PortalUrls.FALLBACK_LOGO },
                                contentDescription = payload.toName,
                                fallbackRes = R.drawable.shri_sanatanam_logo,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = payload.toName.ifBlank { payload.toHandle },
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = DashDarkBhagwa
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (payload.toHandle.isNotBlank()) {
                            Text(
                                text = "@${payload.toHandle.trimStart('@')}",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    color = SwitchActiveGreen
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                LinearProgressIndicator(
                    color = DashBhagwa,
                    trackColor = DashGold.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = payload.statusText,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 11.5.sp,
                        color = DashInkMuted
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
