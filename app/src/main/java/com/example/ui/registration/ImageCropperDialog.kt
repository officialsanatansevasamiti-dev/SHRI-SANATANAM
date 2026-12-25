package com.example.ui.registration

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.WebpUploadAsset
import com.example.ui.theme.PoppinsFontFamily
import com.example.util.RegistrationImageHelper
import kotlinx.coroutines.launch

data class CropRequestSpec(
    val sourceUri: Uri,
    val title: String,
    val aspectRatio: Float,
    val outputWidth: Int,
    val outputHeight: Int,
    val filePrefix: String
)

@Composable
fun ImageCropperDialog(
    spec: CropRequestSpec,
    isHindi: Boolean,
    onDismiss: () -> Unit,
    onCropped: (WebpUploadAsset) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(spec.sourceUri) { mutableStateOf<Bitmap?>(null) }
    var decodeFailed by remember(spec.sourceUri) { mutableStateOf(false) }
    var isCompressing by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    var viewportSize by remember { mutableStateOf(IntSize(1, 1)) }

    LaunchedEffect(spec.sourceUri) {
        decodeFailed = false
        val bmp = RegistrationImageHelper.decodeOrientedBitmap(context, spec.sourceUri)
        if (bmp == null) {
            decodeFailed = true
        } else {
            sourceBitmap = bmp
        }
    }

    Dialog(
        onDismissRequest = { if (!isCompressing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF1A0E09),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("image_cropper_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.title,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFFFDF4D7)
                            )
                        )
                        Text(
                            text = if (isHindi) {
                                "खींचकर सेट करें • WebP (≤ 20 KB) ऑटो-कम्प्रेशन"
                            } else {
                                "Drag & zoom to adjust • Auto WebP (≤ 20 KB)"
                            },
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 11.5.sp,
                                color = Color(0xFFF59E0B)
                            )
                        )
                    }
                    IconButton(
                        onClick = { if (!isCompressing) onDismiss() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                // Crop Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = sourceBitmap
                    if (decodeFailed) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = if (isHindi) {
                                    "फ़ोटो पढ़ने में समस्या आई। कृपया कोई दूसरी फ़ोटो चुनें।"
                                } else {
                                    "Could not load this photo. Please choose another photo."
                                },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = Color(0xFFFDF4D7)
                                )
                            )
                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, Color(0xFFEBD39D))
                            ) {
                                Text(
                                    text = if (isHindi) "वापस जाएं" else "Go Back",
                                    color = Color(0xFFFFB703)
                                )
                            }
                        }
                    } else if (bmp == null) {
                        CircularProgressIndicator(color = Color(0xFFFF8C00))
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(spec.aspectRatio)
                                .clip(RoundedCornerShape(14.dp))
                                .clipToBounds()
                                .background(Color.Black)
                                .onSizeChanged { viewportSize = it }
                                .pointerInput(spec.sourceUri) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val maxPanX = viewportSize.width * 0.45f
                                        val maxPanY = viewportSize.height * 0.45f
                                        offsetX = (offsetX + dragAmount.x).coerceIn(-maxPanX, maxPanX)
                                        offsetY = (offsetY + dragAmount.y).coerceIn(-maxPanY, maxPanY)
                                    }
                                }
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = spec.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offsetX
                                        translationY = offsetY
                                        rotationZ = rotationDegrees
                                    }
                            )

                            // Crop guide frame & thirds grid
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRect(
                                    color = Color(0xFFFFB703),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                                val thirdW = size.width / 3f
                                val thirdH = size.height / 3f
                                val gridColor = Color.White.copy(alpha = 0.35f)
                                drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), 1.dp.toPx())
                                drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), 1.dp.toPx())
                                drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), 1.dp.toPx())
                                drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), 1.dp.toPx())
                            }
                        }
                    }
                }

                // Zoom Slider + Action Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = null,
                            tint = Color(0xFFFFB703),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = scale,
                            onValueChange = { scale = it },
                            valueRange = 1f..3.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFFF8C00),
                                activeTrackColor = Color(0xFFFF8C00)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f },
                            enabled = !isCompressing,
                            border = BorderStroke(1.dp, Color(0xFFEBD39D)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("crop_rotate_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RotateRight,
                                contentDescription = null,
                                tint = Color(0xFFFFB703),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isHindi) "90° घुमाएं" else "Rotate 90°",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFFFDF4D7)
                                )
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                                rotationDegrees = 0f
                            },
                            enabled = !isCompressing,
                            border = BorderStroke(1.dp, Color(0xFFEBD39D)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.8f)
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("crop_reset_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = Color(0xFFFFB703),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isHindi) "रीसेट" else "Reset",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFFFDF4D7)
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isCompressing,
                            border = BorderStroke(1.dp, Color(0xFF9CA3AF)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 50.dp)
                        ) {
                            Text(
                                text = if (isHindi) "रद्द करें" else "Cancel",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                            )
                        }

                        Button(
                            onClick = {
                                val bmp = sourceBitmap ?: return@Button
                                isCompressing = true
                                scope.launch {
                                    val vw = viewportSize.width.coerceAtLeast(1).toFloat()
                                    val vh = viewportSize.height.coerceAtLeast(1).toFloat()
                                    val asset = RegistrationImageHelper.cropAndCompressWebp(
                                        context = context,
                                        sourceBitmap = bmp,
                                        targetAspect = spec.aspectRatio,
                                        scale = scale,
                                        offsetFractionX = offsetX / vw,
                                        offsetFractionY = offsetY / vh,
                                        rotationDegrees = rotationDegrees,
                                        sourceUriString = spec.sourceUri.toString(),
                                        outputWidth = spec.outputWidth,
                                        outputHeight = spec.outputHeight,
                                        filePrefix = spec.filePrefix,
                                        maxBytes = 20 * 1024
                                    )
                                    isCompressing = false
                                    if (asset != null) {
                                        onCropped(asset)
                                    } else {
                                        android.widget.Toast.makeText(
                                            context,
                                            if (isHindi) "फ़ोटो सेव नहीं हो पाई, कृपया फिर प्रयास करें" else "Could not save photo. Please try again.",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            enabled = sourceBitmap != null && !isCompressing,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8C00)),
                            modifier = Modifier
                                .weight(1.3f)
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("crop_save_button")
                        ) {
                            if (isCompressing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isHindi) "क्रॉप और सेव करें" else "Crop & Save",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
