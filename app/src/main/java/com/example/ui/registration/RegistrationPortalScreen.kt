package com.example.ui.registration

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper

@Composable
fun RegistrationPortalScreen(
    initialLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onOpenSamitiRegistration: () -> Unit,
    onOpenSanatanamRegistration: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var language by rememberSaveable { mutableStateOf(initialLanguage) }
    val isHindi = language == AppLanguage.HI
    val context = LocalContext.current

    BackHandler { onBackClick() }

    RegistrationBackground(modifier = modifier.testTag("registration_portal_root")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RegistrationTopBar(
                totalSteps = 0,
                currentStep = 0,
                language = language,
                onBackClick = onBackClick,
                onToggleLanguage = {
                    val next = if (language == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI
                    language = next
                    onLanguageChange(next)
                },
                modifier = Modifier.widthIn(max = 560.dp)
            )

            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isHindi) "पंजीकरण पोर्टल" else "REGISTRATION PORTAL",
                    style = TextStyle(
                        fontFamily = if (isHindi) TiroDevanagariFontFamily else CinzelDecorativeFontFamily,
                        fontWeight = if (isHindi) FontWeight.Normal else FontWeight.Black,
                        fontSize = if (isHindi) 26.sp else 21.sp,
                        color = RegVermilion
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isHindi) {
                        "सनातन सेवा समिति एवं श्री सनातनम् परिवार से जुड़ने हेतु अपना उपयुक्त पंजीकरण चुनें"
                    } else {
                        "Choose your appropriate registration to join Sanatan Seva Samiti & Shri Sanatanam"
                    },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = RegMutedInk
                    ),
                    textAlign = TextAlign.Center
                )

                // Institution 1: Sanatan Seva Samiti
                InstitutionPortalCard(
                    logoUrl = PortalUrls.SAMITI_LOGO,
                    title = if (isHindi) "सनातन सेवा समिति" else "Sanatan Seva Samiti",
                    badge = if (isHindi) "सक्रिय सदस्यता व संगठन" else "Active Organization & Seva",
                    description = if (isHindi) {
                        "राष्ट्र सेवा, गौ सेवा, ग्रंथालय, सामाजिक कल्याण एवं समिति के सक्रिय कार्यकर्ता / पदाधिकारी बनने हेतु संपूर्ण 9-चरणीय पंजीकरण।"
                    } else {
                        "Complete 9-step registration to become an active member or contributor of Sanatan Seva Samiti's social & cultural initiatives."
                    },
                    profileLabel = if (isHindi) "प्रोफ़ाइल देखें" else "View Profile",
                    registerLabel = if (isHindi) "समिति पंजीकरण करें →" else "Samiti Registration →",
                    onProfileClick = { QrAndCardHelper.openExternalUrl(context, PortalUrls.SAMITI_PROFILE) },
                    onRegisterClick = onOpenSamitiRegistration,
                    testTag = "portal_samiti_register_btn"
                )

                // Institution 2: Shri Sanatanam
                InstitutionPortalCard(
                    logoUrl = PortalUrls.FALLBACK_LOGO,
                    title = if (isHindi) "श्री सनातनम्" else "Shri Sanatanam",
                    badge = if (isHindi) "आध्यात्मिक व सामुदायिक मंच" else "Divine Digital Community",
                    description = if (isHindi) {
                        "अपना कस्टम Username चुनें और सनातन संगम, ग्रंथालय, दृश्यम् तथा दिव्य सनातन समुदाय से निःशुल्क जुड़ें।"
                    } else {
                        "Choose your custom Username and join Sanatan Sangam, Granthalay, Drishyam & the Shri Sanatanam community."
                    },
                    profileLabel = if (isHindi) "प्रोफ़ाइल देखें" else "View Profile",
                    registerLabel = if (isHindi) "श्री सनातनम् पंजीकरण →" else "Shri Sanatanam Registration →",
                    onProfileClick = { QrAndCardHelper.openExternalUrl(context, PortalUrls.SANATANAM_PROFILE) },
                    onRegisterClick = onOpenSanatanamRegistration,
                    testTag = "portal_sanatanam_register_btn"
                )

                // 4 Detailed Info Sections matching exact portal sections
                PortalGuideSectionCard(
                    icon = Icons.Rounded.VerifiedUser,
                    title = if (isHindi) "समिति में पंजीकरण क्यों करें?" else "Why Register in Samiti?",
                    body = if (isHindi) {
                        "• आधिकारिक डिजिटल पहचान पत्र (ID Card) एवं सत्यापित सदस्य बैज\n• सनातन सेवा प्रकल्पों, गौ सेवा व सांस्कृतिक आयोजनों में सीधी भागीदारी\n• INR वॉलेट, दान रसीद एवं संगठन स्तर पर कार्य करने का अवसर"
                    } else {
                        "• Official digital ID Card & verified member badge\n• Direct participation in Seva drives, Gau Seva & cultural programs\n• Access to INR Wallet, donation receipts, and regional Samiti leadership"
                    }
                )

                PortalGuideSectionCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isHindi) "श्री सनातनम् में क्या है?" else "What is Inside Shri Sanatanam?",
                    body = if (isHindi) {
                        "• आपका विशेष व्यक्तिगत पोर्टल पृष्ठ (shrisanatanam.com/username)\n• संगम नेटवर्क, वैदिक ग्रंथालय एवं दृश्यम् आध्यात्मिक सामग्री\n• रेफ़रल पुरस्कार एवं सामुदायिक संवाद मंच"
                    } else {
                        "• Your personalized profile handle (shrisanatanam.com/username)\n• Sangam community network, Vedic Granthalay & Drishyam library\n• Referral rewards and community engagement tools"
                    }
                )

                PortalGuideSectionCard(
                    icon = Icons.Rounded.Groups,
                    title = if (isHindi) "दोनों का समन्वय" else "Synergy Between Both",
                    body = if (isHindi) {
                        "एक ही एकीकृत खाते (Unified Account) से आप श्री सनातनम् के डिजिटल समुदाय और सनातन सेवा समिति की जमीनी सेवा गतिविधियों—दोनों का लाभ एक साथ प्राप्त कर सकते हैं।"
                    } else {
                        "With one Unified Account, seamlessly access Shri Sanatanam's digital spiritual community alongside Sanatan Seva Samiti's real-world social service."
                    }
                )

                PortalGuideSectionCard(
                    icon = Icons.Rounded.HowToReg,
                    title = if (isHindi) "पंजीकरण की सरल प्रक्रिया" else "Simple Registration Process",
                    body = if (isHindi) {
                        "1. भाषा और रेफ़रल कोड (यदि हो) चुनें\n2. नाम, यूज़रनेम, जन्मतिथि व पासवर्ड दर्ज करें\n3. ईमेल OTP से सत्यापन करें व प्रोफ़ाइल/कवर फ़ोटो क्रॉप कर अपलोड करें\n4. सबमिट करते ही तुरंत आधिकारिक रसीद (Receipt) प्राप्त करें!"
                    } else {
                        "1. Select language & referral code (optional)\n2. Enter Full Name, Username, DOB & Password\n3. Verify Email via OTP and crop Profile/Cover photos\n4. Submit and receive your official Registration Receipt instantly!"
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun InstitutionPortalCard(
    logoUrl: String,
    title: String,
    badge: String,
    description: String,
    profileLabel: String,
    registerLabel: String,
    onProfileClick: () -> Unit,
    onRegisterClick: () -> Unit,
    testTag: String
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RegCardCream,
        shadowElevation = 6.dp,
        border = BorderStroke(1.3.dp, RegBorderGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(RegOrange, RegVermilion)))
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(logoUrl).crossfade(false).build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontSize = 20.sp,
                            color = RegBrownInk
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(RegBgCream)
                            .border(1.dp, RegBorderGold, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = badge,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = RegVermilion
                            )
                        )
                    }
                }
            }

            Text(
                text = description,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = RegMutedInk
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onProfileClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, RegBorderGold),
                    modifier = Modifier
                        .weight(0.95f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = RegBrownInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = profileLabel,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = RegBrownInk
                        )
                    )
                }

                Button(
                    onClick = onRegisterClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(RegVermilion, RegOrange)))
                        .testTag(testTag)
                ) {
                    Text(
                        text = registerLabel,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PortalGuideSectionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RegCardCream,
        border = BorderStroke(1.dp, RegBorderGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(RegOrange.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = RegVermilion,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontSize = 17.5.sp,
                        color = RegBrownInk
                    )
                )
            }
            Text(
                text = body,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = RegMutedInk
                )
            )
        }
    }
}
