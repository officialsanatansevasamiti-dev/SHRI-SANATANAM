package com.example.ui.astrology

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.PortalUrls

data class AstroServiceItem(
    val id: String,
    val titleHi: String,
    val titleEn: String,
    val subtitleHi: String,
    val subtitleEn: String,
    val icon: ImageVector,
    val url: String = "",
    val badgeHi: String = "",
    val badgeEn: String = ""
)

data class AstroQuestionSlide(
    val id: String,
    val chipHi: String,
    val chipEn: String,
    val titleHi: String,
    val titleEn: String,
    val descHi: String,
    val descEn: String,
    val icon: ImageVector
)

data class AstroConsultOption(
    val id: String,
    val titleHi: String,
    val titleEn: String,
    val descHi: String,
    val descEn: String,
    val tagHi: String,
    val tagEn: String,
    val icon: ImageVector,
    val url: String = ""
)

object VedicAstrologyContent {

    val coreServices: List<AstroServiceItem> = listOf(
        AstroServiceItem(
            id = "janm_kundali",
            titleHi = "जन्म कुंडली",
            titleEn = "Janm Kundali",
            subtitleHi = "ग्रह स्थिति, लग्न व भाव फल",
            subtitleEn = "Planetary chart & Lagna analysis",
            icon = Icons.Rounded.AutoAwesome,
            url = PortalUrls.ASTROLOGY_SEARCH,
            badgeHi = "लाइव",
            badgeEn = "Live"
        ),
        AstroServiceItem(
            id = "kundali_milan",
            titleHi = "कुंडली मिलान",
            titleEn = "Match Making",
            subtitleHi = "अष्टकूट गुण व मांगलिक विचार",
            subtitleEn = "Ashtakoot & Manglik compatibility",
            icon = Icons.Rounded.Favorite,
            badgeHi = "शीघ्र",
            badgeEn = "Soon"
        ),
        AstroServiceItem(
            id = "varshphal",
            titleHi = "वार्षिक फल",
            titleEn = "Varshphal",
            subtitleHi = "वर्ष कुंडली व प्रमुख योग",
            subtitleEn = "Annual chart & key yogas",
            icon = Icons.Rounded.CalendarMonth,
            badgeHi = "शीघ्र",
            badgeEn = "Soon"
        ),
        AstroServiceItem(
            id = "muhurta",
            titleHi = "शुभ मुहूर्त",
            titleEn = "Shubh Muhurta",
            subtitleHi = "विवाह, गृहप्रवेश व कार्य आरंभ",
            subtitleEn = "Auspicious timings for rituals",
            icon = Icons.Rounded.WbSunny,
            badgeHi = "शीघ्र",
            badgeEn = "Soon"
        )
    )

    // 18-slide Question Analysis carousel matching /vedic-astrology-&-guidance/index.php
    val questionSlides: List<AstroQuestionSlide> = listOf(
        AstroQuestionSlide("marriage", "विवाह", "Marriage", "विवाह एवं जीवनसाथी योग", "Marriage & Spouse Timing", "कुंडली में सप्तम भाव एवं शुभ विवाह समय का विश्लेषण।", "Analysis of 7th house and auspicious marriage timing.", Icons.Rounded.Favorite),
        AstroQuestionSlide("career", "करियर", "Career", "करियर एवं पदोन्नति", "Career & Growth", "दशम भाव के अनुसार उचित क्षेत्र एवं उन्नति के अवसर।", "Right profession and growth opportunities via 10th house.", Icons.Rounded.Work),
        AstroQuestionSlide("wealth", "धन", "Wealth", "धन एवं आर्थिक स्थिति", "Wealth & Finance", "धनेश, लाभेश व शुभ धन योगों की विस्तृत समीक्षा।", "Review of wealth houses and prosperity yogas.", Icons.Rounded.CurrencyRupee),
        AstroQuestionSlide("health", "स्वास्थ्य", "Health", "स्वास्थ्य एवं आयुष्य विचार", "Health & Vitality", "लग्न, षष्ठ भाव व ग्रह दशा के अनुसार स्वास्थ्य संकेत।", "Health indicators from Lagna, 6th house and dashas.", Icons.Rounded.HealthAndSafety),
        AstroQuestionSlide("education", "शिक्षा", "Education", "शिक्षा एवं प्रतियोगिता", "Education & Exams", "पंचम भाव के आधार पर अध्ययन दिशा और सफलता योग।", "Study direction and exam success from 5th house.", Icons.Rounded.School),
        AstroQuestionSlide("business", "व्यापार", "Business", "व्यापार व साझेदारी", "Business & Partnership", "नए व्यवसाय, लाभ व साझेदारी में अनुकूल समय।", "Favorable periods for business expansion & partnerships.", Icons.Rounded.BusinessCenter),
        AstroQuestionSlide("foreign", "विदेश", "Foreign", "विदेश यात्रा व निवास", "Foreign Travel & Settlement", "द्वादश भाव व राहु-केतु स्थिति से विदेश योग विचार।", "Foreign travel indications from 12th house & nodes.", Icons.Rounded.FlightTakeoff),
        AstroQuestionSlide("property", "संपत्ति", "Property", "भूमि, भवन व वाहन", "Property & Vehicle", "चतुर्थ भाव से संपत्ति क्रय एवं गृह सुख के योग।", "Insights for home purchase and comforts from 4th house.", Icons.Rounded.Home),
        AstroQuestionSlide("children", "संतान", "Children", "संतान सुख व भविष्य", "Children & Progeny", "पंचम भाव व बृहस्पति कृपा से संतान योग विश्लेषण।", "Progeny timing and guidance through Jupiter & 5th house.", Icons.Rounded.ChildCare),
        AstroQuestionSlide("litigation", "न्यायालय", "Legal", "विवाद व न्यायालयीन विषय", "Disputes & Legal Matters", "षष्ठ भाव व शनि-मंगल प्रभाव से समाधान मार्ग।", "Remedy direction for disputes via 6th house analysis.", Icons.Rounded.Gavel),
        AstroQuestionSlide("spiritual", "आध्यात्म", "Spiritual", "आध्यात्मिक उन्नति व साधना", "Spiritual Growth", "नवम-द्वादश भाव से इष्ट देव व साधना मार्गदर्शन।", "Ishta Devata and sadhana guidance from 9th & 12th house.", Icons.Rounded.SelfImprovement),
        AstroQuestionSlide("peace", "शांति", "Peace", "मानसिक शांति व चंद्र बल", "Mental Peace & Balance", "चंद्रमा व चतुर्थ भाव के आधार पर तनाव मुक्ति उपाय।", "Calming remedies guided by Moon strength & 4th house.", Icons.Rounded.Spa),
        AstroQuestionSlide("love", "प्रेम", "Love", "प्रेम संबंध व सामंजस्य", "Love & Compatibility", "पंचम-सप्तम संबंध से आपसी समझ एवं स्थायित्व।", "Understanding harmony and stability in relationships.", Icons.Rounded.AutoAwesome),
        AstroQuestionSlide("dasha", "दशा", "Dasha", "महादाशा व अंतर्दशा फल", "Mahadasha & Antardasha", "वर्तमान विंशोत्तरी दशा का जीवन के क्षेत्रों पर प्रभाव।", "Impact of active Vimshottari dasha on life areas.", Icons.Rounded.Timeline),
        AstroQuestionSlide("dosh", "दोष", "Doshas", "कालसर्प, मांगलिक व पितृ दोष", "Key Dosha Check", "प्रमुख कुंडली दोषों की पहचान एवं शास्त्रोक्त शांति।", "Identify key doshas with authentic classical remedies.", Icons.Rounded.Psychology),
        AstroQuestionSlide("vastu", "वास्तु", "Vastu", "ग्रह व वास्तु सामंजस्य", "Astro-Vastu Alignment", "जन्म राशि के अनुसार घर व कार्यस्थल की शुभ दिशाएँ।", "Favorable directions aligned with your natal chart.", Icons.Rounded.AccountBalance),
        AstroQuestionSlide("family", "परिवार", "Family", "पारिवारिक सुख व सौहार्द", "Family Harmony", "द्वितीय भाव से कुटुंब एकता और शुभ संस्कार योग।", "Harmony and family unity guided by the 2nd house.", Icons.Rounded.Groups),
        AstroQuestionSlide("karma", "उपाय", "Remedy", "कर्म व विशेष शांति उपाय", "Karmic Remedies", "दान, मंत्र, व्रत एवं सनातन परंपरा के सरल उपाय।", "Simple charity, mantra, and fasting remedies.", Icons.Rounded.VolunteerActivism)
    )

    val guidanceAndRemedies: List<AstroServiceItem> = listOf(
        AstroServiceItem("mantra", "मंत्र एवं जप", "Mantra & Japa", "ग्रह शांति मंत्र", "Planetary chants", Icons.Rounded.MenuBook),
        AstroServiceItem("ratna", "रत्न विचार", "Gemstones", "शुभ रत्न सुझाव", "Auspicious gems", Icons.Rounded.Diamond),
        AstroServiceItem("yantra", "यंत्र एवं पूजा", "Yantra & Puja", "विधि-विधान पूजन", "Sacred rituals", Icons.Rounded.AutoAwesome),
        AstroServiceItem("vrat", "व्रत एवं उपवास", "Vrat & Upvas", "वार अनुसार व्रत", "Weekday fasts", Icons.Rounded.NightsStay),
        AstroServiceItem("daan", "दान एवं सेवा", "Daan & Seva", "सत्कर्म उपाय", "Charity remedies", Icons.Rounded.VolunteerActivism),
        AstroServiceItem("nakshatra", "नक्षत्र ज्ञान", "Nakshatra", "27 नक्षत्र फल", "27 star insights", Icons.Rounded.Star)
    )

    val consultOptions: List<AstroConsultOption> = listOf(
        AstroConsultOption(
            id = "acharya_call",
            titleHi = "आचार्य जी से परामर्श",
            titleEn = "Consult an Acharya",
            descHi = "वैदिक विद्वानों से सीधी ज्योतिष चर्चा व व्यक्तिगत समाधान।",
            descEn = "One-on-one Vedic consultation with experienced Acharyas.",
            tagHi = "शीघ्र उपलब्ध",
            tagEn = "Coming Soon",
            icon = Icons.Rounded.SupportAgent
        ),
        AstroConsultOption(
            id = "written_report",
            titleHi = "विस्तृत कुंडली पत्रिका",
            titleEn = "Detailed Written Report",
            descHi = "जीवन के सभी प्रमुख क्षेत्रों का संपूर्ण शास्त्रोक्त विश्लेषण।",
            descEn = "Comprehensive classical analysis of all major life areas.",
            tagHi = "शीघ्र उपलब्ध",
            tagEn = "Coming Soon",
            icon = Icons.Rounded.AutoStories
        )
    )

    val moreServices: List<AstroServiceItem> = listOf(
        AstroServiceItem("gochar", "ग्रह गोचर", "Planetary Transit", "वर्तमान राशि परिवर्तन", "Current transits", Icons.Rounded.Timeline),
        AstroServiceItem("sade_sati", "साढ़े साती", "Sade Sati", "शनि प्रभाव व शांति", "Saturn period", Icons.Rounded.NightsStay),
        AstroServiceItem("naamkaran", "नामकरण", "Baby Name", "नक्षत्र अनुसार अक्षर", "Nakshatra syllables", Icons.Rounded.ChildCare),
        AstroServiceItem("festivals", "व्रत-त्योहार", "Festivals", "सनातन पर्व कैलेंडर", "Sacred calendar", Icons.Rounded.Celebration)
    )
}
