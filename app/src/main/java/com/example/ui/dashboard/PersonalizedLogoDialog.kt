package com.example.ui.dashboard

import com.example.data.*
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.fillMaxSize

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.DashboardProfile
import com.example.data.EffectiveBrandingState
import com.example.data.IshtDevtaOption
import com.example.data.PersonalizedLogoRepository
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.widget.GranthalayShortcutHelper
import kotlinx.coroutines.launch

@Composable
fun PersonalizedLogoDialog(
    profile: DashboardProfile,
    effectiveBranding: EffectiveBrandingState,
    onDismiss: () -> Unit,
    onBrandingUpdated: (EffectiveBrandingState) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedOption by remember(effectiveBranding) { mutableStateOf(effectiveBranding.selectedOption) }
    var isWorking by remember { mutableStateOf(false) }
    var actionMessage by remember { mutableStateOf<String?>(null) }

    val eligibility = effectiveBranding.eligibility

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 700.dp)
                .testTag("isht_devta_picker_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = DashBgCream,
            border = BorderStroke(1.5.dp, DashGold),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 20.dp)
            ) {
                // Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(DashSindoori, DashBhagwa, DashGold)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "🙏 इष्ट देव Logo चयन (Personalized Edition)",
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "बंद करें",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Eligibility Status Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.2.dp, if (eligibility.isEligible) Color(0xFF2E7D32) else DashBhagwa)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (eligibility.isEligible) {
                                    "✨ आपकी Verified Membership सक्रिय है!"
                                } else {
                                    "🔒 इष्ट देव लोगो सुविधा पात्रता"
                                },
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (eligibility.isEligible) Color(0xFF2E7D32) else DashDarkBhagwa
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (eligibility.isEligible) {
                                    eligibility.reasonHi
                                } else {
                                    eligibility.reasonHi + "\n\n(पात्र 7 प्लान्स: Silver Monthly/Yearly, Gold Lifetime, Bhagwa, Child Monthly/Yearly/Lifetime Verified)"
                                },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = DashInkDark
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (actionMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DashSurfaceCream,
                            border = BorderStroke(1.dp, DashGold)
                        ) {
                            Text(
                                text = actionMessage.orEmpty(),
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.sp,
                                    color = DashDarkBhagwa
                                ),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (eligibility.isEligible) {
                        Text(
                            text = "अपना पसंदीदा इष्ट देव Logo चुनें:",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = DashInkDark
                            )
                        )

                        // 8 Deities Grid (2 columns)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val options = IshtDevtaOption.entries
                            for (chunk in options.chunked(2)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (option in chunk) {
                                        val isSelected = selectedOption == option
                                        Surface(
                                            onClick = { selectedOption = option },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) DashTintBhagwa else Color.White,
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) DashBhagwa else DashBorderGold
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("isht_option_${option.code.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(CircleShape)
                                                        .background(DashSurfaceCream)
                                                        .border(1.dp, DashGold, CircleShape)
                                                        .padding(2.dp)
                                                ) {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context)
                                                            .data(option.logoUrl)
                                                            .crossfade(true)
                                                            .build(),
                                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                        contentDescription = option.hindiName,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(CircleShape)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = option.hindiName,
                                                        style = TextStyle(
                                                            fontFamily = TiroDevanagariFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = DashInkDark
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = option.englishName,
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontSize = 10.sp,
                                                            color = DashInkMuted
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = DashBhagwa,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (chunk.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Action Buttons: Save & Shortcut Update / Reset
                        Button(
                            enabled = !isWorking,
                            onClick = {
                                isWorking = true
                                scope.launch {
                                    val repo = PersonalizedLogoRepository(context)
                                    val res = repo.saveSelectedIshtDevta(selectedOption, profile)
                                    actionMessage = res.message
                                    if (res.ok) {
                                        onBrandingUpdated(res.effectiveBranding)
                                        com.example.util.DynamicAppIconManager.applyIcon(
                                            context,
                                            res.effectiveBranding.selectedOption?.code.orEmpty()
                                        )
                                        Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                        // Also prompt / sync Home Screen personalized shortcut
                                        GranthalayShortcutHelper.pinOrUpdateSanatanamPersonalizedShortcut(
                                            context,
                                            res.effectiveBranding
                                        )
                                    }
                                    isWorking = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DashBhagwa),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("save_isht_logo_btn")
                        ) {
                            if (isWorking) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(imageVector = Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "लागू करें & Home Screen Shortcut अपडेट करें",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            )
                        }

                        if (effectiveBranding.isPersonalizedActive) {
                            OutlinedButton(
                                enabled = !isWorking,
                                onClick = {
                                    isWorking = true
                                    selectedOption = null
                                    scope.launch {
                                        val repo = PersonalizedLogoRepository(context)
                                        val res = repo.saveSelectedIshtDevta(null, profile)
                                        actionMessage = "डिफ़ॉल्ट SANATANAM लोगो पर रीसेट किया गया।"
                                        onBrandingUpdated(res.effectiveBranding)
                                        com.example.util.DynamicAppIconManager.applyIcon(context, "")
                                        GranthalayShortcutHelper.syncOrRevertSanatanamAppShortcut(context, res.effectiveBranding)
                                        isWorking = false
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, DashDarkBhagwa),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 46.dp)
                            ) {
                                Text(
                                    text = "डिफ़ॉल्ट SANATANAM Logo रखें (रीसेट)",
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = DashDarkBhagwa)
                                )
                            }
                        }
                    }

                    // Direct Home Screen App Shortcut Button
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = GranthalayShortcutHelper.pinOrUpdateSanatanamPersonalizedShortcut(
                                    context,
                                    effectiveBranding
                                )
                                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, DashGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pin_sanatanam_shortcut_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                            contentDescription = null,
                            tint = DashDarkBhagwa,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "📱 होम स्क्रीन पर SANATANAM शॉर्टकट जोड़ें",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = DashDarkBhagwa
                            )
                        )
                    }
                }
            }
        }
    }
}
