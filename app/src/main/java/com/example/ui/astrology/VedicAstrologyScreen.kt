package com.example.ui.astrology

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ads.AdController
import com.example.ads.AdPlacement
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamNativeAd
import com.example.data.AstroHistoryCategory
import com.example.data.AstroHistoryEntry
import com.example.data.AstroSlideshow
import com.example.data.AstrologyLocalStore
import com.example.data.SanatanamNetworkClient
import com.example.data.SanatanamRepository
import com.example.data.SavedKundaliEntry
import com.example.data.VedicAstrologyRepository
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun VedicAstrologyScreen(
    initialLanguage: AppLanguage = AppLanguage.HI,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onBackClick: () -> Unit,
    onOpenAppHome: () -> Unit = onBackClick,
    isLoggedInOverride: Boolean? = null,
    userNameOverride: String? = null,
    userHandleOverride: String? = null,
    userPhotoUrlOverride: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeLanguage by rememberSaveable { mutableStateOf(initialLanguage) }
    val isHi = activeLanguage == AppLanguage.HI
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var activeTab by rememberSaveable { mutableStateOf(AstroTab.DASHBOARD) }
    var samvadModeKey by rememberSaveable { mutableStateOf<String?>(null) }

    var topSlideshow by remember { mutableStateOf(AstroSlideshow()) }
    var toastMsg by remember { mutableStateOf<String?>(null) }

    // Real user session & profile (photo + name) — NO Login/Register button in drawer
    val isLoggedIn = isLoggedInOverride ?: remember(context) { SanatanamNetworkClient.isLoggedIn(context) }
    var loadedProfile by remember(context) { mutableStateOf(SanatanamNetworkClient.loadCachedProfile(context)) }

    // Real persisted local records (no mock/fake items)
    var savedKundalis by remember(context) { mutableStateOf(AstrologyLocalStore.loadKundalis(context)) }
    var historyItems by remember(context) { mutableStateOf(AstrologyLocalStore.loadHistory(context)) }

    // Fetch live server-rendered [slideshow id="2"] from render_slideshow.php output
    LaunchedEffect(Unit) {
        topSlideshow = VedicAstrologyRepository.fetchTopSlideshow(context)
    }

    // Refresh logged-in user profile in background so avatar photo & name are always fresh
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn && userNameOverride == null) {
            runCatching {
                SanatanamRepository(context).fetchDashboard().onSuccess { fresh ->
                    loadedProfile = fresh
                }
            }
        }
    }

    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(2200L)
            toastMsg = null
        }
    }

    val effectiveUserName = remember(userNameOverride, loadedProfile, isHi, isLoggedIn) {
        if (!isLoggedIn) ""
        else userNameOverride ?: loadedProfile?.let { p ->
            if (isHi) p.naamHindi.ifBlank { p.nameEnglish }.ifBlank { p.username }
            else p.nameEnglish.ifBlank { p.naamHindi }.ifBlank { p.username }
        }.orEmpty()
    }

    val effectiveUserHandle = remember(userHandleOverride, loadedProfile, isLoggedIn) {
        if (!isLoggedIn) ""
        else userHandleOverride ?: loadedProfile?.username.orEmpty()
    }

    val effectiveUserPhoto = remember(userPhotoUrlOverride, loadedProfile, isLoggedIn) {
        if (!isLoggedIn) ""
        else userPhotoUrlOverride ?: loadedProfile?.profilePhoto1x1.orEmpty()
    }

    val effectiveUserSubtitle = remember(loadedProfile, isHi, isLoggedIn) {
        if (!isLoggedIn) ""
        else loadedProfile?.effectiveMembershipLabel?.ifBlank {
            if (isHi) "सनातनम् साधक" else "Sanatanam Member"
        } ?: if (isHi) "सनातनम् साधक" else "Sanatanam Member"
    }

    val setLanguage: (AppLanguage) -> Unit = { target ->
        activeLanguage = target
        onLanguageChange(target)
    }

    val showToast: (String) -> Unit = { msg -> toastMsg = msg }

    val logHistory: (AstroHistoryEntry) -> Unit = { entry ->
        historyItems = AstrologyLocalStore.addHistoryEntry(context, entry)
    }

    val openUrlOrToast: (String, String?, String?) -> Unit = { url, titleHi, titleEn ->
        if (url.isBlank()) {
            toastMsg = if (isHi) "जल्द उपलब्ध होगा" else "Coming soon"
        } else {
            if (!titleHi.isNullOrBlank() || !titleEn.isNullOrBlank()) {
                logHistory(
                    AstroHistoryEntry(
                        category = AstroHistoryCategory.SERVICE,
                        titleHi = titleHi.orEmpty().ifBlank { titleEn.orEmpty() },
                        titleEn = titleEn.orEmpty().ifBlank { titleHi.orEmpty() },
                        subtitleHi = "पोर्टल सेवा खोली गई",
                        subtitleEn = "Portal service opened",
                        statusHi = "देखा गया",
                        statusEn = "Viewed"
                    )
                )
            }
            openAstroExternalUrl(context, url) {
                toastMsg = if (isHi) "लिंक खोला नहीं जा सका" else "Unable to open link"
            }
        }
    }

    val handleServiceClick: (AstroServiceDef) -> Unit = { def ->
        when (def.key) {
            "bookCall", "bookMeeting", "contactAstro", "prashnVishleshan" -> {
                samvadModeKey = def.key
                activeTab = AstroTab.SAMVAD
            }
            "history" -> {
                activeTab = AstroTab.HISTORY
            }
            "myKundali", "allKundali", "kundaliBanwayein", "patrika" -> {
                activeTab = AstroTab.MY_KUNDALI
            }
            else -> {
                if (def.url.isNotBlank()) {
                    openUrlOrToast(def.url, def.titleHi, def.titleEn)
                } else {
                    logHistory(
                        AstroHistoryEntry(
                            category = AstroHistoryCategory.SERVICE,
                            titleHi = def.titleHi,
                            titleEn = def.titleEn,
                            subtitleHi = "ज्योतिषीय सेवा परामर्श के लिए संवाद में जाएँ",
                            subtitleEn = "Opened from Vedic Astrology dashboard",
                            statusHi = "परामर्श",
                            statusEn = "Consult"
                        )
                    )
                    samvadModeKey = "prashnVishleshan"
                    activeTab = AstroTab.SAMVAD
                }
            }
        }
    }

    val greeting = remember(isHi) {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> if (isHi) "सुप्रभात 🙏 नमस्ते" else "Good morning 🙏 Namaste"
            hour < 17 -> if (isHi) "शुभ दोपहर 🙏 नमस्ते" else "Good afternoon 🙏 Namaste"
            else -> if (isHi) "शुभ संध्या 🙏 नमस्ते" else "Good evening 🙏 Namaste"
        }
    }

    val todayFormatted = remember(isHi) {
        val locale = if (isHi) Locale.forLanguageTag("hi-IN") else Locale.forLanguageTag("en-IN")
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale))
    }

    BackHandler {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            activeTab != AstroTab.DASHBOARD -> activeTab = AstroTab.DASHBOARD
            else -> onBackClick()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AstroFullDrawerSheet(
                isHi = isHi,
                isLoggedIn = isLoggedIn,
                userDisplayName = effectiveUserName,
                userHandle = effectiveUserHandle,
                userSubtitle = effectiveUserSubtitle,
                userPhotoUrl = effectiveUserPhoto,
                onClose = { scope.launch { drawerState.close() } },
                onItemClick = { def ->
                    scope.launch { drawerState.close() }
                    handleServiceClick(def)
                },
                onBackToPortal = {
                    scope.launch { drawerState.close() }
                    onOpenAppHome()
                }
            )
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("vedic_astrology_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AstroBg)
        ) {
            // Subtle warm ambient backdrop & drifting sparkles (#spark)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFF5E6), AstroBg, Color(0xFFFFF6EA))
                        )
                    )
            )
            AstroAmbientSparkles(modifier = Modifier.fillMaxSize())

            Column(modifier = Modifier.fillMaxSize()) {
                // Sticky Glassmorphic Header (.top)
                AstroGlassTopHeader(
                    isHi = isHi,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onSelectLanguage = setLanguage
                )

                // Active Tab Body
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Crossfade(
                        targetState = activeTab,
                        animationSpec = tween(200),
                        label = "astro_tab_switch"
                    ) { tab ->
                        when (tab) {
                            AstroTab.DASHBOARD -> {
                                LazyColumn(
                                    contentPadding = PaddingValues(
                                        top = 14.dp,
                                        bottom = 122.dp,
                                        start = 18.dp,
                                        end = 18.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(28.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    // 1) Top Server-Rendered Slideshow ([slideshow id="2"] from render_slideshow.php)
                                    if (topSlideshow.slides.isNotEmpty()) {
                                        item(key = "astro_top_slideshow") {
                                            AstroTopSlideshowBanner(
                                                slideshow = topSlideshow,
                                                onSlideClick = { link -> openUrlOrToast(link, "बैनर विवरण", "Banner Link") }
                                            )
                                        }
                                    }

                                    // 2) Hero Section with Spinning Hindi Zodiac Wheel & Search Bar
                                    item(key = "astro_hero") {
                                        AstroHeroSection(
                                            isHi = isHi,
                                            greeting = greeting,
                                            onSearchClick = {
                                                openUrlOrToast(
                                                    VedicAstrologyContent.LINK_SEARCH,
                                                    "जन्म कुंडली खोजें",
                                                    "Search Janm Kundali"
                                                )
                                            }
                                        )
                                    }

                                    // 3) Today's Sanatan Panchang Card
                                    item(key = "astro_panchang") {
                                        AstroPanchangBannerCard(
                                            isHi = isHi,
                                            todayFormatted = todayFormatted,
                                            onClick = {
                                                openUrlOrToast(
                                                    VedicAstrologyContent.LINK_PANCHANG,
                                                    "सनातन पंचांग",
                                                    "Sanatan Panchang"
                                                )
                                            }
                                        )
                                    }

                                    // 4) Core Services — Kundali Services
                                    item(key = "astro_kundali_section") {
                                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                            AstroSectionHeading(
                                                eyebrow = if (isHi) "मुख्य सेवाएँ" else "Core services",
                                                titleStart = if (isHi) "कुंडली " else "Kundali ",
                                                titleGradient = if (isHi) "सेवाएँ" else "services"
                                            )
                                            AstroFeaturedKundaliRow(
                                                isHi = isHi,
                                                onCreateClick = { activeTab = AstroTab.MY_KUNDALI },
                                                onMilanClick = {
                                                    samvadModeKey = "contactAstro"
                                                    activeTab = AstroTab.SAMVAD
                                                }
                                            )
                                            AstroDashedServiceGrid(
                                                items = VedicAstrologyContent.kundaliGridKeys.map {
                                                    VedicAstrologyContent.servicesByKey.getValue(it)
                                                },
                                                isHi = isHi,
                                                onItemClick = handleServiceClick
                                            )
                                        }
                                    }

                                    // 5) 18-Slide Question Analysis Carousel
                                    item(key = "astro_prashn_section") {
                                        AstroQuestionSlideshowSection(
                                            isHi = isHi,
                                            onAskQuestion = {
                                                samvadModeKey = "prashnVishleshan"
                                                activeTab = AstroTab.SAMVAD
                                            }
                                        )
                                    }

                                    // Smart Native Ad Slot 0 (well-spaced between carousel & guidance)
                                    if (AdController.isPlacementAllowed(AdPlacement.JYOTISH_ASTROLOGY)) {
                                        item(key = "astro_native_ad_0") {
                                            SanatanamNativeAd(
                                                placement = AdPlacement.JYOTISH_ASTROLOGY,
                                                slotKey = AdController.slotKey(
                                                    placement = AdPlacement.JYOTISH_ASTROLOGY,
                                                    itemIndexZeroBased = 0,
                                                    scopeId = "dashboard"
                                                ),
                                                style = NativeAdStyle.LISTING_COMPACT,
                                                testTag = "astro_native_ad_0",
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                        }
                                    }

                                    // 6) Guidance & Remedies (alt gold-gradient tiles)
                                    item(key = "astro_guidance_section") {
                                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                            AstroSectionHeading(
                                                eyebrow = if (isHi) "परामर्श सेवाएँ" else "Guidance",
                                                titleStart = if (isHi) "मार्गदर्शन व " else "Guidance & ",
                                                titleGradient = if (isHi) "उपाय" else "remedies"
                                            )
                                            AstroDashedServiceGrid(
                                                items = VedicAstrologyContent.guidanceGridKeys.map {
                                                    VedicAstrologyContent.servicesByKey.getValue(it)
                                                },
                                                isHi = isHi,
                                                onItemClick = handleServiceClick
                                            )
                                        }
                                    }

                                    // 7) Consult an Astrologer
                                    item(key = "astro_consult_section") {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            AstroSectionHeading(
                                                eyebrow = if (isHi) "ज्योतिषी परामर्श" else "Consult an Astrologer",
                                                titleStart = if (isHi) "सीधे " else "Talk to an ",
                                                titleGradient = if (isHi) "ज्योतिषी से मिलें" else "astrologer"
                                            )
                                            VedicAstrologyContent.consultKeys.forEach { key ->
                                                val def = VedicAstrologyContent.servicesByKey.getValue(key)
                                                AstroConsultRowCard(
                                                    def = def,
                                                    isHi = isHi,
                                                    onClick = { handleServiceClick(def) }
                                                )
                                            }
                                        }
                                    }

                                    // 8) More Services
                                    item(key = "astro_more_section") {
                                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                            AstroSectionHeading(
                                                eyebrow = if (isHi) "अन्य ज्योतिषीय सेवाएँ" else "Other Jyotish services",
                                                titleStart = if (isHi) "और भी " else "More ",
                                                titleGradient = if (isHi) "सेवाएँ" else "services"
                                            )
                                            AstroDashedServiceGrid(
                                                items = VedicAstrologyContent.otherGridKeys.map {
                                                    VedicAstrologyContent.servicesByKey.getValue(it)
                                                },
                                                isHi = isHi,
                                                onItemClick = handleServiceClick
                                            )
                                        }
                                    }

                                    // 9) Our Jyotish Parampara Card
                                    item(key = "astro_parampara_section") {
                                        AstroParamparaCard(
                                            isHi = isHi,
                                            onClick = {
                                                openUrlOrToast(
                                                    VedicAstrologyContent.LINK_PARAMPARA,
                                                    "हमारी ज्योतिषीय परंपरा",
                                                    "Our Jyotish Parampara"
                                                )
                                            }
                                        )
                                    }

                                    // Smart Native Ad Slot 1 (well-spaced after parampara section)
                                    if (AdController.isPlacementAllowed(AdPlacement.JYOTISH_ASTROLOGY) &&
                                        AdController.maxNativeAdsFor(AdPlacement.JYOTISH_ASTROLOGY) >= 2
                                    ) {
                                        item(key = "astro_native_ad_1") {
                                            SanatanamNativeAd(
                                                placement = AdPlacement.JYOTISH_ASTROLOGY,
                                                slotKey = AdController.slotKey(
                                                    placement = AdPlacement.JYOTISH_ASTROLOGY,
                                                    itemIndexZeroBased = 1,
                                                    scopeId = "dashboard"
                                                ),
                                                style = NativeAdStyle.FEED_MEDIUM,
                                                testTag = "astro_native_ad_1",
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                        }
                                    }

                                    // 10) Big Astro Image Frame (https://shrisanatanam.com/media/astro.php)
                                    item(key = "astro_big_image_section") {
                                        AstroBigImageFrame(isHi = isHi)
                                    }
                                }
                            }

                            AstroTab.SAMVAD -> {
                                AstroSamvadPage(
                                    isHi = isHi,
                                    defaultName = effectiveUserName,
                                    initialModeKey = samvadModeKey,
                                    onSubmitRequest = { modeHi, modeEn, topic, detailSummary ->
                                        logHistory(
                                            AstroHistoryEntry(
                                                category = AstroHistoryCategory.SAMVAD,
                                                titleHi = modeHi,
                                                titleEn = modeEn,
                                                subtitleHi = topic,
                                                subtitleEn = topic,
                                                statusHi = "अनुरोध दर्ज",
                                                statusEn = "Recorded",
                                                detail = detailSummary
                                            )
                                        )
                                    },
                                    onOpenHistory = { activeTab = AstroTab.HISTORY },
                                    onOpenSearch = {
                                        openUrlOrToast(
                                            VedicAstrologyContent.LINK_SEARCH,
                                            "जन्म कुंडली खोजें",
                                            "Search Janm Kundali"
                                        )
                                    },
                                    onShowToast = showToast
                                )
                            }

                            AstroTab.HISTORY -> {
                                AstroHistoryPage(
                                    isHi = isHi,
                                    historyItems = historyItems,
                                    onDeleteItem = { id ->
                                        historyItems = AstrologyLocalStore.deleteHistoryEntry(context, id)
                                    },
                                    onClearAll = {
                                        historyItems = AstrologyLocalStore.clearHistory(context)
                                        showToast(if (isHi) "इतिहास साफ़ कर दिया गया" else "History cleared")
                                    },
                                    onGoSamvad = { activeTab = AstroTab.SAMVAD },
                                    onGoKundali = { activeTab = AstroTab.MY_KUNDALI }
                                )
                            }

                            AstroTab.MY_KUNDALI -> {
                                AstroMyKundaliPage(
                                    isHi = isHi,
                                    isLoggedIn = isLoggedIn,
                                    userDisplayName = effectiveUserName,
                                    userHandle = effectiveUserHandle,
                                    userPhotoUrl = effectiveUserPhoto,
                                    kundalis = savedKundalis,
                                    onSaveKundali = { entry: SavedKundaliEntry ->
                                        savedKundalis = AstrologyLocalStore.saveKundali(context, entry)
                                        logHistory(
                                            AstroHistoryEntry(
                                                category = AstroHistoryCategory.KUNDALI,
                                                titleHi = "कुंडली: ${entry.name}",
                                                titleEn = "Kundali: ${entry.name}",
                                                subtitleHi = listOf(entry.birthDate, entry.birthTime, entry.birthPlace)
                                                    .filter { it.isNotBlank() }.joinToString(" • "),
                                                subtitleEn = listOf(entry.birthDate, entry.birthTime, entry.birthPlace)
                                                    .filter { it.isNotBlank() }.joinToString(" • "),
                                                statusHi = "सहेजी गई",
                                                statusEn = "Saved"
                                            )
                                        )
                                    },
                                    onDeleteKundali = { id ->
                                        savedKundalis = AstrologyLocalStore.deleteKundali(context, id)
                                        showToast(if (isHi) "कुंडली विवरण हटाया गया" else "Kundali entry removed")
                                    },
                                    onOpenSearch = {
                                        openUrlOrToast(
                                            VedicAstrologyContent.LINK_SEARCH,
                                            "जन्म कुंडली खोजें",
                                            "Search Janm Kundali"
                                        )
                                    },
                                    onOpenPanchang = {
                                        openUrlOrToast(
                                            VedicAstrologyContent.LINK_PANCHANG,
                                            "सनातन पंचांग",
                                            "Sanatan Panchang"
                                        )
                                    },
                                    onOpenSamvad = {
                                        samvadModeKey = "bookCall"
                                        activeTab = AstroTab.SAMVAD
                                    },
                                    onShowToast = showToast
                                )
                            }
                        }
                    }
                }
            }

            // Docked 5-slot Astrology Footer with elevated Center Shri Sanatanam Logo -> App Home Page
            VedicAstrologyFooterBar(
                isHi = isHi,
                selectedTab = activeTab,
                onSelectTab = { tab ->
                    activeTab = tab
                    if (tab == AstroTab.SAMVAD && samvadModeKey == null) {
                        samvadModeKey = "bookCall"
                    }
                },
                onOpenAppHome = onOpenAppHome,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(30f)
            )

            // Floating Dark Toast Pill matching #toast (above footer bar)
            AnimatedVisibility(
                visible = !toastMsg.isNullOrBlank(),
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 104.dp, start = 20.dp, end = 20.dp)
                    .zIndex(50f)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AstroInk,
                    shadowElevation = 12.dp,
                    modifier = Modifier.testTag("astro_toast")
                ) {
                    Text(
                        text = toastMsg.orEmpty(),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        ),
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AstroGlassTopHeader(
    isHi: Boolean,
    onMenuClick: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AstroBg.copy(alpha = 0.88f))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Rounded white gold-bordered menu button (.ib)
            Surface(
                onClick = onMenuClick,
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AstroGold.copy(alpha = 0.45f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("astro_menu_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = if (isHi) "मेनू" else "Menu",
                        tint = AstroDeep,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            // Center title (.ttl)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Sanatanam",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontSize = 23.sp,
                        lineHeight = 25.sp,
                        brush = AstroBrandGrad
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isHi) "वैदिक एस्ट्रोलॉजी एंड गाइडेंस" else "VEDIC ASTROLOGY & GUIDANCE",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.8.sp,
                        letterSpacing = if (isHi) 0.4.sp else 1.2.sp,
                        color = AstroOrange
                    ),
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }

            // EN / हि pill toggle (.lang)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AstroCream)
                    .border(1.dp, AstroGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AstroLangPillButton(
                    label = "EN",
                    selected = !isHi,
                    onClick = { onSelectLanguage(AppLanguage.EN) },
                    testTag = "astro_lang_en"
                )
                AstroLangPillButton(
                    label = "हि",
                    selected = isHi,
                    onClick = { onSelectLanguage(AppLanguage.HI) },
                    testTag = "astro_lang_hi"
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(AstroGold.copy(alpha = 0.28f))
        )
    }
}

@Composable
private fun AstroLangPillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 40.dp, minHeight = 42.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) AstroInk else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.5.sp,
                color = if (selected) Color.White else AstroMute
            )
        )
    }
}

@Composable
private fun AstroHeroSection(
    isHi: Boolean,
    greeting: String,
    onSearchClick: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "btn_shine")
    val shineOffset by inf.animateFloat(
        initialValue = -0.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing)),
        label = "shine_x"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        // Spinning Hindi Zodiac Wheel positioned to the right just like CSS right:-92px top:-8px
        AstroZodiacWheel(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 92.dp, y = (-12).dp)
                .size(276.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Text(
                text = greeting,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = AstroOrange
                )
            )
            Spacer(modifier = Modifier.height(8.dp))

            val headline = buildAnnotatedString {
                withStyle(SpanStyle(color = AstroInk)) {
                    append(if (isHi) "सितारों को पढ़ें,\n" else "Read the stars,\n")
                }
                withStyle(SpanStyle(brush = AstroBrandGrad, fontStyle = FontStyle.Italic)) {
                    append(if (isHi) "धर्म के संग चलें" else "walk with dharma")
                }
            }
            Text(
                text = headline,
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontSize = 40.sp,
                    lineHeight = 42.sp
                ),
                modifier = Modifier.widthIn(max = 278.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isHi) {
                    "वैदिक ज्योतिष की प्रामाणिक सेवाएँ — कुंडली, पंचांग, मुहूर्त और परामर्श, एक ही स्थान पर।"
                } else {
                    "Authentic Vedic astrology services — kundali, panchang, muhurat and consultation, all in one place."
                },
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = AstroMute
                ),
                modifier = Modifier.widthIn(max = 266.dp)
            )
            Spacer(modifier = Modifier.height(22.dp))

            // White Gold-Bordered Search Bar (.search) with Shimmer Gradient Button (.btn.p)
            Surface(
                onClick = onSearchClick,
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, AstroGold.copy(alpha = 0.58f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 58.dp)
                    .testTag("astro_search_kundali_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = AstroOrange,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = if (isHi) "जन्म कुंडली खोजें" else "Find Janm Kundali",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color(0xFF9A7C66)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 46.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(AstroBrandGrad),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val sx = size.width * shineOffset
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                                    start = Offset(sx, 0f),
                                    end = Offset(sx + size.width * 0.45f, size.height * 0.25f)
                                )
                            )
                        }
                        Text(
                            text = if (isHi) "खोजें" else "Search",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = Color.White
                            ),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun openAstroExternalUrl(context: Context, url: String, onError: () -> Unit) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        onError()
    }
}
