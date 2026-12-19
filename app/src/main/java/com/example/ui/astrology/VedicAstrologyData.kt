package com.example.ui.astrology

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.PortalUrls

// Exact color tokens from /astrology/index.php
internal val AstroBg = Color(0xFFFFFAF2)
internal val AstroCream = Color(0xFFFFF1DC)
internal val AstroSaffron = Color(0xFFFF8A1F)
internal val AstroOrange = Color(0xFFF2600C)
internal val AstroSindoor = Color(0xFFD62E1B)
internal val AstroDeep = Color(0xFF8F1D0E)
internal val AstroGold = Color(0xFFC8962E)
internal val AstroGold2 = Color(0xFFF4D98A)
internal val AstroInk = Color(0xFF2A1208)
internal val AstroMute = Color(0xFF7B5B48)

internal val AstroBrandGrad = Brush.linearGradient(
    colors = listOf(Color(0xFFFFB02E), Color(0xFFFF7A12), Color(0xFFD62E1B))
)

internal val AstroGoldTileGrad = Brush.linearGradient(
    colors = listOf(Color(0xFFF4D98A), Color(0xFFC8962E))
)

data class AstroServiceDef(
    val key: String,
    val icon: ImageVector,
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String = "",
    val subtitleHi: String = "",
    val url: String = "",
    val isAltGold: Boolean = false
)

data class AstroQuestionItem(
    val icon: ImageVector,
    val tagEn: String,
    val tagHi: String,
    val titleEn: String,
    val titleHi: String,
    val questionEn: String,
    val questionHi: String,
    val descEn: String,
    val descHi: String,
    val gradientColors: List<Color>,
    val iconAccent: Color
)

data class AstroDrawerGroup(
    val titleEn: String,
    val titleHi: String,
    val hot: Boolean = false,
    val items: List<AstroServiceDef>
)

object VedicAstrologyContent {

    // Exact LINKS config from /astrology/index.php
    val LINK_PANCHANG = PortalUrls.ASTROLOGY_PANCHANG
    val LINK_PARAMPARA = PortalUrls.ASTROLOGY_PARAMPARA
    val LINK_SEARCH = PortalUrls.ASTROLOGY_SEARCH
    val LINK_LOGIN = PortalUrls.PORTAL_HOME
    val LINK_ASTRO_IMAGE = PortalUrls.ASTROLOGY_HERO_IMAGE

    val HINDI_RASHIS = listOf(
        "मेष", "वृषभ", "मिथुन", "कर्क", "सिंह", "कन्या",
        "तुला", "वृश्चिक", "धनु", "मकर", "कुंभ", "मीन"
    )

    val servicesByKey: Map<String, AstroServiceDef> = listOf(
        AstroServiceDef("myKundali", Icons.Rounded.GridView, "Your Kundali", "आपकी कुंडली"),
        AstroServiceDef("allKundali", Icons.Rounded.Layers, "All Kundalis", "सभी कुंडलियाँ"),
        AstroServiceDef("history", Icons.Rounded.History, "History", "इतिहास", isAltGold = true),
        AstroServiceDef("patrika", Icons.Rounded.Description, "Get Patrika Made", "पत्रिका बनवाएँ"),
        AstroServiceDef("kundaliBanwayein", Icons.Rounded.AutoAwesome, "Create Kundali", "कुंडली बनवाएँ"),
        AstroServiceDef("janmVishleshan", Icons.AutoMirrored.Rounded.TrendingUp, "Janm Kundali Analysis", "जन्म कुंडली विश्लेषण"),
        AstroServiceDef("milan", Icons.Rounded.FavoriteBorder, "Kundali Milan", "कुंडली मिलान"),
        AstroServiceDef("prashnKundali", Icons.AutoMirrored.Rounded.HelpOutline, "Prashn Kundali Analysis", "प्रश्न कुंडली विश्लेषण"),
        AstroServiceDef("faladesh", Icons.Rounded.AutoStories, "Faladesh", "फलादेश"),
        AstroServiceDef("muhurat", Icons.Rounded.Schedule, "Muhurat Analysis", "मुहूर्त विश्लेषण", isAltGold = true),
        AstroServiceDef("ank", Icons.Rounded.Tag, "Ank Jyotish", "अंक ज्योतिष", isAltGold = true),
        AstroServiceDef("rashifal", Icons.Rounded.WbSunny, "Rashifal", "राशिफल", isAltGold = true),
        AstroServiceDef("puja", Icons.Rounded.LocalFireDepartment, "Puja & Upay Advice", "पूजा एवं उपाय परामर्श", isAltGold = true),
        AstroServiceDef("ratna", Icons.Rounded.Diamond, "Ratna Advice", "रत्न परामर्श", isAltGold = true),
        AstroServiceDef(
            "bookCall", Icons.Rounded.Call,
            "Book Astrologer Call", "ज्योतिषी परामर्श बुकिंग — कॉल",
            "Speak to an expert on a phone call", "फ़ोन कॉल पर विशेषज्ञ से बात करें"
        ),
        AstroServiceDef(
            "bookMeeting", Icons.Rounded.Videocam,
            "Book Astrologer Meeting", "ज्योतिषी परामर्श बुकिंग — मीटिंग",
            "Face-to-face video consultation", "आमने-सामने वीडियो परामर्श"
        ),
        AstroServiceDef(
            "contactAstro", Icons.Rounded.ChatBubbleOutline,
            "Contact an Astrologer", "ज्योतिषी से संपर्क करें",
            "Send your query directly", "अपनी जिज्ञासा सीधे भेजें"
        ),
        AstroServiceDef(
            "prashnVishleshan", Icons.AutoMirrored.Rounded.HelpOutline,
            "Prashn Vishleshan", "प्रश्न विश्लेषण",
            "Get answers to your specific question", "अपने प्रश्न का समाधान पाएँ"
        ),
        AstroServiceDef("namkaran", Icons.Rounded.Person, "Namkaran", "नामकरण"),
        AstroServiceDef("gunMilan", Icons.Rounded.Favorite, "Var-Vadhu Gun Milan", "वर-वधू गुण मिलान"),
        AstroServiceDef("agnivas", Icons.Rounded.LocalFireDepartment, "Agnivas", "अग्निवास"),
        AstroServiceDef("dishashool", Icons.Rounded.Explore, "Dishashool", "दिशाशूल"),
        AstroServiceDef("dishaSoochak", Icons.Rounded.Navigation, "Disha Soochak", "दिशा सूचक"),
        AstroServiceDef("ghaat", Icons.Rounded.Explore, "Ghaat Chakra", "घात चक्र"),
        AstroServiceDef("panchang", Icons.Rounded.CalendarMonth, "Sanatan Panchang", "सनातन पंचांग", url = LINK_PANCHANG),
        AstroServiceDef("parampara", Icons.Rounded.HistoryEdu, "Our Jyotish Parampara", "हमारी ज्योतिषीय परंपरा", url = LINK_PARAMPARA)
    ).associateBy { it.key }

    val kundaliGridKeys = listOf("patrika", "janmVishleshan", "prashnKundali", "faladesh", "myKundali", "allKundali")
    val guidanceGridKeys = listOf("muhurat", "ank", "rashifal", "puja", "ratna", "history")
    val consultKeys = listOf("bookCall", "bookMeeting", "contactAstro", "prashnVishleshan")
    val otherGridKeys = listOf("namkaran", "gunMilan", "agnivas", "dishashool", "dishaSoochak", "ghaat")

    val drawerGroups: List<AstroDrawerGroup> = listOf(
        AstroDrawerGroup("My account", "मेरा खाता", hot = true, items = listOf("myKundali", "allKundali", "history").map { servicesByKey.getValue(it) }),
        AstroDrawerGroup("Panchang & Parampara", "पंचांग व परंपरा", items = listOf("panchang", "parampara").map { servicesByKey.getValue(it) }),
        AstroDrawerGroup("Kundali", "कुंडली", items = listOf("patrika", "kundaliBanwayein", "janmVishleshan", "milan", "prashnKundali", "faladesh").map { servicesByKey.getValue(it) }),
        AstroDrawerGroup("Guidance", "मार्गदर्शन", items = guidanceGridKeys.map { servicesByKey.getValue(it) }),
        AstroDrawerGroup("Consult", "परामर्श", items = consultKeys.map { servicesByKey.getValue(it) }),
        AstroDrawerGroup("Other services", "अन्य सेवाएँ", items = otherGridKeys.map { servicesByKey.getValue(it) })
    )

    // Exact s0..s6 slide gradients from /astrology/index.php
    private val slideThemes: List<Pair<List<Color>, Color>> = listOf(
        listOf(Color(0xFFFF9A1F), Color(0xFFE8431F)) to Color(0xFFE8431F),
        listOf(Color(0xFFC8962E), Color(0xFFE9712B)) to Color(0xFFB5780F),
        listOf(Color(0xFFFF7A12), Color(0xFFB8200F)) to Color(0xFFD62E1B),
        listOf(Color(0xFFFFB02E), Color(0xFFF2600C)) to Color(0xFFF2600C),
        listOf(Color(0xFFE8431F), Color(0xFF8F1D0E)) to Color(0xFFB8200F),
        listOf(Color(0xFFF2A32E), Color(0xFFD6561B)) to Color(0xFFC94A12),
        listOf(Color(0xFFD6561B), Color(0xFF7A180B)) to Color(0xFF9A200F)
    )

    private fun q(
        idx: Int,
        icon: ImageVector,
        tagEn: String, tagHi: String,
        titleEn: String, titleHi: String,
        qEn: String, qHi: String,
        dEn: String, dHi: String
    ): AstroQuestionItem {
        val (colors, accent) = slideThemes[idx % slideThemes.size]
        return AstroQuestionItem(icon, tagEn, tagHi, titleEn, titleHi, qEn, qHi, dEn, dHi, colors, accent)
    }

    // Exact 18 SL slides from /astrology/index.php
    val questionSlides: List<AstroQuestionItem> = listOf(
        q(0, Icons.Rounded.WorkOutline, "Career", "कार्यक्षेत्र", "Career & Workplace", "कार्यक्षेत्र व करियर", "Which career path suits me best?", "मेरे लिए कौन-सा करियर मार्ग सर्वोत्तम है?", "Know the right direction, timing and growth in your field of work.", "अपने कार्यक्षेत्र में सही दिशा, समय और उन्नति जानिए।"),
        q(1, Icons.Rounded.BusinessCenter, "Business", "व्यापार", "Business & Trade", "व्यापार व व्यवसाय", "Is this the right time to start my business?", "क्या व्यापार आरंभ करने का यह उचित समय है?", "Choose the right moment to start, expand or partner in business.", "व्यापार आरंभ करने, बढ़ाने या साझेदारी के लिए सही समय चुनिए।"),
        q(2, Icons.Rounded.Badge, "Job", "नौकरी", "Job & Service", "नौकरी व सेवा", "Are there chances of a job change or promotion?", "क्या नौकरी में बदलाव या पदोन्नति के योग हैं?", "Get clarity on job change, promotion and the right opportunity.", "नौकरी में बदलाव, पदोन्नति और सही अवसर पर स्पष्टता पाइए।"),
        q(3, Icons.Rounded.AccountBalance, "Government Job", "सरकारी नौकरी", "Government Job", "सरकारी नौकरी", "Are there yogas for a government job?", "क्या सरकारी नौकरी के योग हैं?", "See the strength of your chart for competitive exams and public service.", "प्रतियोगी परीक्षा और सरकारी सेवा के लिए अपनी कुंडली का बल देखिए।"),
        q(4, Icons.Rounded.School, "Education", "पढ़ाई", "Education & Studies", "शिक्षा व पढ़ाई", "Which field of study will bring me success?", "किस विषय की पढ़ाई मुझे सफलता दिलाएगी?", "Guidance on subjects, exams and the path of higher studies.", "विषय, परीक्षा और उच्च शिक्षा के मार्ग पर मार्गदर्शन।"),
        q(5, Icons.Rounded.Favorite, "Marriage", "विवाह", "Marriage Yogas", "विवाह के योग", "When will I get married? Check the marriage yogas.", "मेरा विवाह कब होगा? विवाह के योग देखें।", "Insight on marriage timing, the right partner and family harmony.", "विवाह के समय, उचित जीवनसाथी और पारिवारिक सामंजस्य पर दृष्टि।"),
        q(6, Icons.Rounded.ChildCare, "Child", "संतान", "Yogas for Childbirth", "संतान प्राप्ति के योग", "Are there yogas for having a child, and when?", "क्या संतान प्राप्ति के योग हैं, और कब?", "Understand the fifth house, timing of childbirth and supportive remedies.", "पंचम भाव, संतान प्राप्ति का समय और सहायक उपाय समझिए।"),
        q(7, Icons.Rounded.FavoriteBorder, "Relationship", "प्रेम संबंध", "Love & Relationship", "प्रेम व संबंध", "Will my relationship last long?", "क्या मेरा संबंध दीर्घकाल तक चलेगा?", "Know the compatibility, trust and future of your relationship.", "अपने संबंध की अनुकूलता, विश्वास और भविष्य को जानिए।"),
        q(8, Icons.Rounded.CurrencyRupee, "Wealth", "धन", "Wealth & Finance", "धन व आर्थिक स्थिति", "When will my financial condition improve?", "मेरी आर्थिक स्थिति कब सुधरेगी?", "See the yogas of income, savings, debt and growth of wealth.", "आय, बचत, ऋण और धन-वृद्धि के योग देखिए।"),
        q(9, Icons.Rounded.MonitorHeart, "Health", "स्वास्थ्य", "Health & Wellbeing", "स्वास्थ्य व कल्याण", "What do my health tendencies indicate?", "मेरी कुंडली स्वास्थ्य के बारे में क्या संकेत देती है?", "Understand health tendencies and the remedies that support you.", "स्वास्थ्य की प्रवृत्तियाँ और सहायक उपाय समझिए।"),
        q(10, Icons.Rounded.Home, "Property", "संपत्ति", "Property & Home", "संपत्ति व गृह", "Are there yogas to buy a house or land?", "क्या घर या भूमि खरीदने के योग हैं?", "Guidance on buying property, building a home and house-warming.", "संपत्ति खरीदने, घर बनाने और गृह-प्रवेश पर मार्गदर्शन।"),
        q(11, Icons.Rounded.DirectionsCar, "Vehicle", "वाहन", "Vehicle Purchase", "वाहन खरीद", "When is the auspicious time to buy a vehicle?", "वाहन खरीदने का शुभ समय कब है?", "Find the right day and planetary support for a new vehicle.", "नए वाहन के लिए उचित दिन और ग्रहों का सहयोग जानिए।"),
        q(12, Icons.Rounded.FlightTakeoff, "Abroad", "विदेश", "Foreign Travel & Settlement", "विदेश यात्रा व निवास", "Are there chances to go or settle abroad?", "क्या विदेश जाने या वहाँ बसने के योग हैं?", "See the yogas for foreign travel, study abroad and settlement.", "विदेश यात्रा, विदेश में शिक्षा और बसने के योग देखिए।"),
        q(13, Icons.Rounded.Gavel, "Legal", "न्यायालय", "Court & Legal Matters", "न्यायालय व कानूनी मामले", "How will my legal case turn out?", "मेरे मुकदमे का परिणाम कैसा रहेगा?", "Understand the strength of your chart in disputes and legal matters.", "विवाद और कानूनी मामलों में अपनी कुंडली का बल समझिए।"),
        q(14, Icons.Rounded.Groups, "Family", "परिवार", "Family Peace", "पारिवारिक सुख", "Will there be peace and harmony in my family?", "क्या मेरे परिवार में सुख-शांति बनी रहेगी?", "Insight on family bonds, domestic peace and relations with elders.", "पारिवारिक संबंध, गृह-शांति और बड़ों से संबंधों पर दृष्टि।"),
        q(15, Icons.Rounded.Shield, "Manglik Dosh", "मांगलिक दोष", "Manglik Dosh", "मांगलिक दोष", "Do I have Manglik dosh, and what is the remedy?", "क्या मुझमें मांगलिक दोष है, और उसका उपाय क्या है?", "Check the placement of Mars and the effective remedies for it.", "मंगल की स्थिति देखिए और उसके प्रभावी उपाय जानिए।"),
        q(16, Icons.Rounded.NightsStay, "Sade Sati", "साढ़ेसाती", "Shani Sade Sati", "शनि की साढ़ेसाती", "How will Sade Sati affect me?", "साढ़ेसाती मुझ पर कैसा प्रभाव डालेगी?", "Know the phase, its effects and the remedies to ease Saturn’s transit.", "इसका चरण, प्रभाव और शनि के गोचर को सरल बनाने वाले उपाय जानिए।"),
        q(17, Icons.Rounded.Shield, "Kaal Sarp Dosh", "कालसर्प दोष", "Kaal Sarp Dosh", "कालसर्प दोष", "Is there Kaal Sarp dosh in my chart?", "क्या मेरी कुंडली में कालसर्प दोष है?", "Examine Rahu-Ketu placement and the right puja for relief.", "राहु-केतु की स्थिति देखिए और शांति के लिए उचित पूजा जानिए।")
    )
}
