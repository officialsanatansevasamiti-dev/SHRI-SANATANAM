package com.example.ui.astrology

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val AstroMaroonDeep = Color(0xFF400D05)
private val AstroMaroonMid = Color(0xFF7D2109)
private val AstroSaffron = Color(0xFFE05612)
private val AstroBhagwa = Color(0xFFFF7A00)
private val AstroGold = Color(0xFFD4AF37)
private val AstroGoldBright = Color(0xFFFFF2B8)
private val AstroCreamBg = Color(0xFFFFFBF2)
private val AstroCardBg = Color(0xFFFFFFFF)
private val AstroInkDark = Color(0xFF3A0C06)
private val AstroInkMuted = Color(0xFF744234)
private val AstroSoftTint = Color(0xFFFFF2DA)

private val AstroHeaderBrush = Brush.horizontalGradient(
    colors = listOf(AstroMaroonDeep, AstroMaroonMid, AstroMaroonDeep)
)

private val AstroHeroBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF4D1006), Color(0xFF8C2A08), Color(0xFFD85812))
)

@Composable
fun VedicAstrologyScreen(
    initialLanguage: AppLanguage = AppLanguage.HI,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeLanguage by rememberSaveable { mutableStateOf(initialLanguage) }
    val isHi = activeLanguage == AppLanguage.HI
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val questionPagerState = rememberPagerState(pageCount = { VedicAstrologyContent.questionSlides.size })

    val toggleLanguage = {
        val next = if (activeLanguage == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI
        activeLanguage = next
        onLanguageChange(next)
    }

    val showComingSoon: (String) -> Unit = { title ->
        val msg = if (isHi) {
            "$title — शीघ्र उपलब्ध होगा"
        } else {
            "$title — Coming Soon"
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    val openUrl: (String, String) -> Unit = { url, label ->
        if (url.isBlank()) {
            showComingSoon(label)
        } else {
            openExternalAstroUrl(context, url)
        }
    }

    BackHandler {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            onBackClick()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AstroDrawerContent(
                isHi = isHi,
                onClose = { scope.launch { drawerState.close() } },
                onBackToPortal = {
                    scope.launch { drawerState.close() }
                    onBackClick()
                },
                onOpenPanchang = {
                    scope.launch { drawerState.close() }
                    openUrl(PortalUrls.ASTROLOGY_PANCHANG, if (isHi) "आज का पंचांग" else "Today's Panchang")
                },
                onOpenSearch = {
                    scope.launch { drawerState.close() }
                    openUrl(PortalUrls.ASTROLOGY_SEARCH, if (isHi) "जन्म कुंडली" else "Janm Kundali")
                },
                onOpenParampara = {
                    scope.launch { drawerState.close() }
                    openUrl(PortalUrls.ASTROLOGY_PARAMPARA, if (isHi) "कुल परंपरा" else "Kul Parampara")
                },
                onScrollToSection = { itemIndex ->
                    scope.launch {
                        drawerState.close()
                        listState.animateScrollToItem(itemIndex)
                    }
                }
            )
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("vedic_astrology_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AstroCreamBg)
        ) {
            // Sticky Top Header
            AstroTopHeader(
                isHi = isHi,
                onMenuClick = { scope.launch { drawerState.open() } },
                onBackClick = onBackClick,
                onToggleLanguage = toggleLanguage
            )

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                // 0) Hero Banner with Spinning Vedic Zodiac Wheel
                item(key = "astro_hero") {
                    AstroHeroCard(
                        isHi = isHi,
                        onOpenKundaliSearch = {
                            openUrl(
                                PortalUrls.ASTROLOGY_SEARCH,
                                if (isHi) "जन्म कुंडली खोजें" else "Search Janm Kundali"
                            )
                        }
                    )
                }

                // 1) Today's Sanatan Panchang Card
                item(key = "astro_panchang") {
                    AstroPanchangCard(
                        isHi = isHi,
                        onOpenPanchang = {
                            openUrl(
                                PortalUrls.ASTROLOGY_PANCHANG,
                                if (isHi) "आज का पंचांग" else "Today's Panchang"
                            )
                        }
                    )
                }

                // 2) Core Kundali Services (2x2 Grid)
                item(key = "astro_services") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AstroSectionTitle(
                            title = if (isHi) "मुख्य ज्योतिष सेवाएं" else "Core Astrology Services",
                            subtitle = if (isHi) "कुंडली, मिलान, वार्षिक फल एवं शुभ मुहूर्त" else "Kundali, compatibility, annual chart & muhurta"
                        )
                        val rows = VedicAstrologyContent.coreServices.chunked(2)
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { item ->
                                    AstroServiceTile(
                                        item = item,
                                        isHi = isHi,
                                        onClick = {
                                            openUrl(item.url, if (isHi) item.titleHi else item.titleEn)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // 3) 18-Slide Question Analysis Carousel + Quick Chips
                item(key = "astro_questions") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AstroSectionTitle(
                            title = if (isHi) "प्रश्न विश्लेषण (18 विषय)" else "Question Analysis (18 Topics)",
                            subtitle = if (isHi) "अपने जीवन प्रश्न का चयन करें" else "Choose a topic to explore Vedic insight"
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(VedicAstrologyContent.questionSlides) { idx, slide ->
                                val selected = questionPagerState.currentPage == idx
                                Surface(
                                    onClick = { scope.launch { questionPagerState.animateScrollToPage(idx) } },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) AstroMaroonMid else AstroCardBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) AstroGold else AstroGold.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("astro_q_chip_${slide.id}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = if (isHi) slide.chipHi else slide.chipEn,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = if (selected) AstroGoldBright else AstroInkDark
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalPager(
                            state = questionPagerState,
                            pageSpacing = 10.dp,
                            contentPadding = PaddingValues(end = 18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("astro_question_pager")
                        ) { page ->
                            val slide = VedicAstrologyContent.questionSlides[page]
                            Surface(
                                onClick = { showComingSoon(if (isHi) slide.titleHi else slide.titleEn) },
                                shape = RoundedCornerShape(20.dp),
                                color = AstroCardBg,
                                border = BorderStroke(1.dp, AstroGold.copy(alpha = 0.7f)),
                                shadowElevation = 3.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(AstroSoftTint)
                                            .border(1.2.dp, AstroGold, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = slide.icon,
                                            contentDescription = null,
                                            tint = AstroMaroonMid,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${page + 1}/18 • " + if (isHi) slide.chipHi else slide.chipEn,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = AstroSaffron
                                            )
                                        )
                                        Text(
                                            text = if (isHi) slide.titleHi else slide.titleEn,
                                            style = TextStyle(
                                                fontFamily = if (isHi) TiroDevanagariFontFamily else PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = AstroInkDark
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isHi) slide.descHi else slide.descEn,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 12.sp,
                                                lineHeight = 18.sp,
                                                color = AstroInkMuted
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4) Guidance & Remedies (3-column tiles)
                item(key = "astro_remedies") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AstroSectionTitle(
                            title = if (isHi) "मार्गदर्शन एवं उपाय" else "Guidance & Remedies",
                            subtitle = if (isHi) "मंत्र, रत्न, यंत्र, व्रत एवं दान समाधान" else "Mantra, gemstone, yantra, fasting & charity remedies"
                        )
                        VedicAstrologyContent.guidanceAndRemedies.chunked(3).forEach { triplet ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                triplet.forEach { item ->
                                    Surface(
                                        onClick = { showComingSoon(if (isHi) item.titleHi else item.titleEn) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = AstroCardBg,
                                        border = BorderStroke(1.dp, AstroGold.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 96.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(AstroSoftTint),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = null,
                                                    tint = AstroSaffron,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = if (isHi) item.titleHi else item.titleEn,
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.5.sp,
                                                    color = AstroInkDark
                                                ),
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5) Consult an Astrologer
                item(key = "astro_consult") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AstroSectionTitle(
                            title = if (isHi) "आचार्य परामर्श" else "Consult an Astrologer",
                            subtitle = if (isHi) "अनुभवी वैदिक ज्योतिषाचार्यों से मार्गदर्शन" else "Guidance from experienced Vedic Acharyas"
                        )
                        VedicAstrologyContent.consultOptions.forEach { option ->
                            Surface(
                                onClick = { openUrl(option.url, if (isHi) option.titleHi else option.titleEn) },
                                shape = RoundedCornerShape(18.dp),
                                color = AstroCardBg,
                                border = BorderStroke(1.2.dp, AstroGold.copy(alpha = 0.65f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(AstroHeroBrush),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = option.icon,
                                            contentDescription = null,
                                            tint = AstroGoldBright,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isHi) option.titleHi else option.titleEn,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                color = AstroInkDark
                                            )
                                        )
                                        Text(
                                            text = if (isHi) option.descHi else option.descEn,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp,
                                                color = AstroInkMuted
                                            )
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = AstroSoftTint,
                                        border = BorderStroke(0.8.dp, AstroGold)
                                    ) {
                                        Text(
                                            text = if (isHi) option.tagHi else option.tagEn,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.sp,
                                                color = AstroMaroonMid
                                            ),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 6) More Services Grid
                item(key = "astro_more") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AstroSectionTitle(
                            title = if (isHi) "अन्य सेवाएं" else "More Services",
                            subtitle = if (isHi) "गोचर, साढ़े साती, नामकरण व पर्व कैलेंडर" else "Transits, Sade Sati, naming & festivals"
                        )
                        VedicAstrologyContent.moreServices.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { item ->
                                    AstroServiceTile(
                                        item = item,
                                        isHi = isHi,
                                        onClick = { showComingSoon(if (isHi) item.titleHi else item.titleEn) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 7) Kul Parampara Card
                item(key = "astro_parampara") {
                    Surface(
                        onClick = {
                            openUrl(
                                PortalUrls.ASTROLOGY_PARAMPARA,
                                if (isHi) "कुल परंपरा" else "Kul Parampara"
                            )
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = AstroMaroonDeep,
                        border = BorderStroke(1.5.dp, AstroGold),
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("astro_parampara_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(AstroMaroonMid)
                                    .border(1.2.dp, AstroGoldBright, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HistoryEdu,
                                    contentDescription = null,
                                    tint = AstroGoldBright,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHi) "कुल परंपरा एवं वंशावली" else "Kul Parampara & Lineage",
                                    style = TextStyle(
                                        fontFamily = if (isHi) TiroDevanagariFontFamily else PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = AstroGoldBright
                                    )
                                )
                                Text(
                                    text = if (isHi) {
                                        "अपने कुलदेवता, गोत्र एवं पारंपरिक मार्गदर्शन से जुड़ें"
                                    } else {
                                        "Explore your Kuldevta, Gotra & ancestral guidance"
                                    },
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 12.sp,
                                        color = AstroGoldBright.copy(alpha = 0.85f)
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = AstroGoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 8) Big Featured Astro Image Frame
                item(key = "astro_big_media") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = AstroCardBg,
                        border = BorderStroke(1.5.dp, AstroGold),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(PortalUrls.ASTROLOGY_HERO_IMAGE)
                                    .crossfade(true)
                                    .build(),
                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                contentDescription = if (isHi) "वैदिक एस्ट्रोलॉजी एंड गाइडेंस" else "Vedic Astrology & Guidance",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AstroSoftTint)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isHi) {
                                    "॥ सनातनम् ज्योतिष • वेद नेत्रं ज्योतिषम् ॥"
                                } else {
                                    "Sanatanam Astrology • Vedic Guidance"
                                },
                                style = TextStyle(
                                    fontFamily = if (isHi) TiroDevanagariFontFamily else CinzelDecorativeFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = AstroMaroonMid
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AstroTopHeader(
    isHi: Boolean,
    onMenuClick: () -> Unit,
    onBackClick: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AstroHeaderBrush)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.testTag("astro_menu_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = if (isHi) "मेनू खोलें" else "Open menu",
                    tint = AstroGoldBright
                )
            }
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.testTag("astro_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = if (isHi) "वापस" else "Back",
                    tint = AstroGoldBright
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = if (isHi) "वैदिक एस्ट्रोलॉजी एंड गाइडेंस" else "Vedic Astrology & Guidance",
                    style = TextStyle(
                        fontFamily = if (isHi) TiroDevanagariFontFamily else PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = AstroGoldBright
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isHi) "सनातनम् ज्योतिष" else "Sanatanam Astrology",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 10.5.sp,
                        color = AstroGoldBright.copy(alpha = 0.8f)
                    ),
                    maxLines = 1
                )
            }
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(50),
                color = Color(0xFF340905),
                border = BorderStroke(1.dp, AstroGold),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .padding(end = 6.dp)
                    .testTag("astro_lang_toggle")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = if (isHi) "EN" else "हिं",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = AstroGoldBright
                        )
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(AstroGold)
        )
    }
}

@Composable
private fun AstroHeroCard(
    isHi: Boolean,
    onOpenKundaliSearch: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "zodiac_wheel_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "zodiac_angle"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, AstroGold),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(AstroHeroBrush)
                .padding(horizontal = 18.dp, vertical = 22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Spinning Vedic Zodiac Wheel Canvas
                Box(
                    modifier = Modifier.size(132.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(angle)
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerR = size.minDimension / 2f - 4f
                        val innerR = outerR * 0.68f
                        val coreR = outerR * 0.34f

                        drawCircle(
                            color = AstroGoldBright.copy(alpha = 0.85f),
                            radius = outerR,
                            center = center,
                            style = Stroke(width = 2.5f)
                        )
                        drawCircle(
                            color = AstroGold.copy(alpha = 0.8f),
                            radius = innerR,
                            center = center,
                            style = Stroke(width = 1.8f)
                        )
                        drawCircle(
                            color = AstroGoldBright.copy(alpha = 0.7f),
                            radius = coreR,
                            center = center,
                            style = Stroke(width = 1.5f)
                        )
                        for (i in 0 until 12) {
                            val rad = (i * 30.0) * PI / 180.0
                            val sx = center.x + (coreR * cos(rad)).toFloat()
                            val sy = center.y + (coreR * sin(rad)).toFloat()
                            val ex = center.x + (outerR * cos(rad)).toFloat()
                            val ey = center.y + (outerR * sin(rad)).toFloat()
                            drawLine(
                                color = AstroGoldBright.copy(alpha = 0.55f),
                                start = Offset(sx, sy),
                                end = Offset(ex, ey),
                                strokeWidth = 1.4f
                            )
                            val dotRad = ((i * 30.0) + 15.0) * PI / 180.0
                            val dx = center.x + (((outerR + innerR) / 2f) * cos(dotRad)).toFloat()
                            val dy = center.y + (((outerR + innerR) / 2f) * sin(dotRad)).toFloat()
                            drawCircle(
                                color = AstroGoldBright,
                                radius = 3.6f,
                                center = Offset(dx, dy)
                            )
                        }
                    }
                    Text(
                        text = "ॐ",
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = AstroGoldBright
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (isHi) "वैदिक एस्ट्रोलॉजी एंड गाइडेंस" else "Vedic Astrology & Guidance",
                    style = TextStyle(
                        fontFamily = if (isHi) TiroDevanagariFontFamily else CinzelDecorativeFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 28.sp,
                        color = AstroGoldBright
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isHi) {
                        "शास्त्रोक्त पंचांग, जन्म कुंडली, 18-विषय प्रश्न विश्लेषण एवं सनातन मार्गदर्शन"
                    } else {
                        "Classical Panchang, Birth Chart, 18-Topic Question Analysis & Vedic Guidance"
                    },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = Color(0xFFFFF4D6)
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onOpenKundaliSearch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AstroGoldBright,
                        contentColor = AstroMaroonDeep
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("astro_search_kundali_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isHi) "जन्म कुंडली खोजें / बनाएं" else "Search / Create Janm Kundali",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun AstroPanchangCard(
    isHi: Boolean,
    onOpenPanchang: () -> Unit
) {
    val todayLabel = remember(isHi) {
        val locale = if (isHi) Locale.forLanguageTag("hi-IN") else Locale.ENGLISH
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale))
    }

    Surface(
        onClick = onOpenPanchang,
        shape = RoundedCornerShape(20.dp),
        color = AstroCardBg,
        border = BorderStroke(1.2.dp, AstroGold),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("astro_panchang_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(AstroSoftTint)
                    .border(1.2.dp, AstroGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = AstroBhagwa,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isHi) "आज का सनातन पंचांग" else "Today's Sanatan Panchang",
                    style = TextStyle(
                        fontFamily = if (isHi) TiroDevanagariFontFamily else PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = AstroInkDark
                    )
                )
                Text(
                    text = todayLabel,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = AstroSaffron
                    )
                )
                Text(
                    text = if (isHi) "तिथि, वार, नक्षत्र, योग व राहुकाल देखने के लिए टैप करें" else "Tap to view live Tithi, Nakshatra, Yoga & Rahukaal",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 11.5.sp,
                        color = AstroInkMuted
                    )
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = AstroMaroonMid,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AstroServiceTile(
    item: AstroServiceItem,
    isHi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = AstroCardBg,
        border = BorderStroke(1.dp, AstroGold.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 112.dp)
            .testTag("astro_service_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AstroSoftTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = AstroMaroonMid,
                        modifier = Modifier.size(21.dp)
                    )
                }
                val badge = if (isHi) item.badgeHi else item.badgeEn
                if (badge.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (item.url.isNotBlank()) Color(0xFFE7F6EA) else AstroSoftTint,
                        border = BorderStroke(
                            0.8.dp,
                            if (item.url.isNotBlank()) Color(0xFF2D8A4E) else AstroGold
                        )
                    ) {
                        Text(
                            text = badge,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (item.url.isNotBlank()) Color(0xFF1F6A3A) else AstroMaroonMid
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = if (isHi) item.titleHi else item.titleEn,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = AstroInkDark
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isHi) item.subtitleHi else item.subtitleEn,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = AstroInkMuted
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AstroSectionTitle(
    title: String,
    subtitle: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = AstroInkDark
            )
        )
        Text(
            text = subtitle,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontSize = 12.sp,
                color = AstroInkMuted
            )
        )
    }
}

@Composable
private fun AstroDrawerContent(
    isHi: Boolean,
    onClose: () -> Unit,
    onBackToPortal: () -> Unit,
    onOpenPanchang: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenParampara: () -> Unit,
    onScrollToSection: (Int) -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = AstroCreamBg,
        modifier = Modifier.width(296.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AstroHeroBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isHi) "वैदिक एस्ट्रोलॉजी एंड गाइडेंस" else "Vedic Astrology & Guidance",
                            style = TextStyle(
                                fontFamily = if (isHi) TiroDevanagariFontFamily else PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = AstroGoldBright
                            )
                        )
                        Text(
                            text = if (isHi) "सनातनम् ज्योतिष" else "Sanatanam Astrology",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 11.5.sp,
                                color = AstroGoldBright.copy(alpha = 0.85f)
                            )
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isHi) "बंद करें" else "Close",
                            tint = AstroGoldBright
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AstroDrawerItem(if (isHi) "मुख्य पृष्ठ" else "Dashboard Home", Icons.Rounded.Home) { onScrollToSection(0) }
            AstroDrawerItem(if (isHi) "आज का पंचांग" else "Today's Panchang", Icons.Rounded.WbSunny, onOpenPanchang)
            AstroDrawerItem(if (isHi) "जन्म कुंडली खोजें" else "Janm Kundali Search", Icons.Rounded.Search, onOpenSearch)
            AstroDrawerItem(if (isHi) "मुख्य सेवाएं" else "Core Services", Icons.Rounded.AutoAwesome) { onScrollToSection(2) }
            AstroDrawerItem(if (isHi) "प्रश्न विश्लेषण (18)" else "Question Analysis (18)", Icons.Rounded.CalendarMonth) { onScrollToSection(3) }
            AstroDrawerItem(if (isHi) "कुल परंपरा" else "Kul Parampara", Icons.Rounded.HistoryEdu, onOpenParampara)

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 16.dp),
                color = AstroGold.copy(alpha = 0.45f)
            )

            AstroDrawerItem(
                label = if (isHi) "श्री सनातनम् पर वापस लौटें" else "Back to Shri Sanatanam",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                onClick = onBackToPortal
            )
        }
    }
}

@Composable
private fun AstroDrawerItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AstroMaroonMid,
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = AstroInkDark
            )
        )
    }
}

private fun openExternalAstroUrl(context: Context, rawUrl: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "लिंक खोला नहीं जा सका।", Toast.LENGTH_SHORT).show()
    }
}
