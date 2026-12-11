package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.PortalUrls
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

@Composable
fun SanatanamComingSoonDialog(
    featureTitle: String,
    isHindi: Boolean = true,
    onDismiss: () -> Unit
) {
    val safeTitle = featureTitle.ifBlank {
        if (isHindi) "यह सुविधा" else "This Feature"
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFFAF4E8),
            border = BorderStroke(1.5.dp, Color(0xFFD4AF37)),
            shadowElevation = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFD4AF37), Color(0xFF8C2A08))
                            )
                        )
                        .padding(2.5.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color(0xFFFFF4C2), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    RemoteCircleImage(
                        url = PortalUrls.OFFICIAL_LOGO,
                        contentDescription = "Shri Sanatanam",
                        fallbackRes = R.drawable.shri_sanatanam_logo,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                Text(
                    text = safeTitle,
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 26.sp,
                        color = Color(0xFF4E100D)
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isHindi) {
                        "यह सुविधा जल्द ही आ रही है। हम इसे अगले अपडेट में ऐप के भीतर ही जोड़ेंगे।"
                    } else {
                        "This feature is coming soon. We will update it natively inside the app in the next update."
                    },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 21.sp,
                        color = Color(0xFF3A1A10)
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4E100D),
                        contentColor = Color(0xFFFFF4C2)
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = if (isHindi) "ठीक है" else "OK",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    )
                }
            }
        }
    }
}
