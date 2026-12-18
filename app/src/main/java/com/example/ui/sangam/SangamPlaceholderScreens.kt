package com.example.ui.sangam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdMobBanner
import com.example.data.PortalUrls
import com.example.R
import com.example.ui.components.ImperialDharmaIcons
import com.example.ui.components.RemoteCircleImage
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

@Composable
fun SangamHomePlaceholderScreen(
    onOpenFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    SangamPlaceholderCanvas(
        title = "॥ श्री सनातनम् संगम ॥",
        subtitle = "संगम मुख्य पृष्ठ जल्द ही आ रहा है",
        helperText = "अभी आप संगम फ़ीड, स्टोरीज़, लाइक, नमस्कार और सेव की हुई पोस्ट्स का आनंद ले सकते हैं।",
        icon = ImperialDharmaIcons.Trishool,
        useOfficialLogo = true,
        actionLabel = "संगम फ़ीड देखें",
        onAction = onOpenFeed,
        testTag = "sangam_home_placeholder",
        modifier = modifier
    )
}

@Composable
fun SangamSearchPlaceholderScreen(
    onOpenFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    SangamPlaceholderCanvas(
        title = "संगम सर्च",
        subtitle = "खोज पृष्ठ जल्द ही आ रहा है",
        helperText = "यहाँ से आप भक्तों, संतों, संगठनों और दिव्य पोस्ट्स को खोज पाएंगे। खोज का सेटअप अगले चरण में जोड़ा जाएगा।",
        icon = Icons.Rounded.Search,
        useOfficialLogo = false,
        actionLabel = "फ़ीड पर वापस जाएं",
        onAction = onOpenFeed,
        testTag = "sangam_search_placeholder",
        modifier = modifier
    )
}

@Composable
fun SangamDrishyamPlaceholderScreen(
    onOpenFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    SangamPlaceholderCanvas(
        title = "दृश्यम (Drishyam)",
        subtitle = "आध्यात्मिक वीडियो व रील्स जल्द आ रहे हैं",
        helperText = "दिव्य वीडियो कथाएं, भजन व रील्स का सेटअप अगले चरण में जोड़ा जाएगा।",
        icon = Icons.Rounded.OndemandVideo,
        useOfficialLogo = false,
        actionLabel = "संगम फ़ीड देखें",
        onAction = onOpenFeed,
        testTag = "sangam_drishyam_placeholder",
        modifier = modifier
    )
}

@Composable
fun SangamShrutiPlaceholderScreen(
    onOpenFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    SangamPlaceholderCanvas(
        title = "श्रुति (Shruti)",
        subtitle = "दिव्य ऑडियो ग्रंथ, भजन व कथाएं जल्द आ रहे हैं",
        helperText = "यहाँ आप श्रीमद्भगवद्गीता, रामायण, स्तोत्र व आध्यात्मिक प्रवचन सुन पाएंगे।",
        icon = Icons.Rounded.Headphones,
        useOfficialLogo = false,
        actionLabel = "संगम फ़ीड देखें",
        onAction = onOpenFeed,
        testTag = "sangam_shruti_placeholder",
        modifier = modifier
    )
}

@Composable
private fun SangamPlaceholderCanvas(
    title: String,
    subtitle: String,
    helperText: String,
    icon: ImageVector,
    useOfficialLogo: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SangamCreamBg)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = SangamCreamCard,
                border = BorderStroke(1.2.dp, SangamGold.copy(alpha = 0.65f)),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (useOfficialLogo) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(SangamGold)
                                .padding(2.5.dp)
                                .clip(CircleShape)
                        ) {
                            RemoteCircleImage(
                                url = PortalUrls.OFFICIAL_LOGO,
                                contentDescription = title,
                                fallbackRes = R.drawable.shri_sanatanam_logo,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(SangamSindooriBtnBrush)
                                .border(2.dp, SangamGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = SangamGoldBright,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 30.sp,
                            color = SangamMaroonDarkInk
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = SangamBhagwaOrange
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = helperText,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                            color = SangamInkBody.copy(alpha = 0.78f)
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onAction,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SangamMaroonPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        )
                    }
                }
            }
        }
        AdMobBanner(
            backgroundColor = SangamCreamBg,
            testTag = "${testTag}_ad_banner"
        )
    }
}
