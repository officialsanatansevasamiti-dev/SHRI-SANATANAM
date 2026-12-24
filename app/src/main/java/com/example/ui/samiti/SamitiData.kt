package com.example.ui.samiti

import android.net.Uri
import androidx.compose.ui.graphics.Color

// Exact palette matching the provided Samiti HTML design
val SamitiSaffron = Color(0xFFFF7A00)
val SamitiDeepOrange = Color(0xFFB83B00)
val SamitiGold = Color(0xFFFFC247)
val SamitiWarmCream = Color(0xFFFFFAF4)
val SamitiInk = Color(0xFF3B1A06)
val SamitiHeroStart = Color(0xFFE86F00)
val SamitiHeroMid = Color(0xFFCF4F00)
val SamitiHeroEnd = Color(0xFF8F2700)
val SamitiTileBorder = Color(0xFFFFD2A0)
val SamitiTileCreamBottom = Color(0xEEFFF1E0)
val SamitiTileCreamTop = Color(0xEEFFFFFF)
val SamitiSenaStart = Color(0xFFC44500)
val SamitiSenaEnd = Color(0xFF7D2000)
val SamitiSenaSubGold = Color(0xFFFFD774)
val SamitiCardBg = Color(0xEEFFFFFF)
val SamitiLinkBg = Color(0xFFFFF1E0)
val SamitiGuruGradTop = Color(0xFFFFE3BD)
val SamitiGuruGradBottom = Color(0xFFFFF6EA)
val SamitiJoinBtnBg = Color(0xFFC44500)

object SamitiConstants {
    const val BASE_URL = "https://shrisanatanam.com/"
    const val COVER_IMAGE_URL = "https://shrisanatanam.com/media/covers/sanatan-seva-samiti-20261204100857-368f1b.webp"
    const val MAIN_LOGO_URL = "https://shrisanatanam.com/media/dp/sanatan-seva-samiti-20261204100857-47b997.webp"
    const val OFFICIAL_WEBSITE = "https://sanatansevasamiti.shrisanatanam.com/"
    const val OFFICIAL_WEBSITE_LABEL = "sanatansevasamiti.shrisanatanam.com"
    const val PHONE_DISPLAY = "+91 9425739360"
    const val PHONE_TEL = "tel:+919425739360"
    const val WHATSAPP_NUMBER = "919425739360"
    const val EMAIL_ADDRESS = "sanatansevasamiti@shrisanatanam.com"
    const val ADDRESS_TEXT = "House number - 488, ward number 07, Near primary school, morena goun"

    fun profileUrl(username: String): String =
        "${BASE_URL}sangam/${Uri.encode(username)}"

    fun dpUrl(filename: String): String =
        "${BASE_URL}media/dp/$filename"

    fun whatsappUrl(message: String): String =
        "https://wa.me/$WHATSAPP_NUMBER?text=${Uri.encode(message)}"
}

enum class SamitiOrgType {
    MAIN,
    SEVA,
    SENA
}

data class SamitiOrgItem(
    val username: String,
    val name: String,
    val logoFile: String,
    val summary: String,
    val goals: List<String>,
    val about: String,
    val works: List<String>,
    val howToJoin: String,
    val type: SamitiOrgType = SamitiOrgType.SEVA
) {
    val logoUrl: String get() = SamitiConstants.dpUrl(logoFile)
    val sangamProfileUrl: String get() = SamitiConstants.profileUrl(username)
}

val SamitiOrganizations: List<SamitiOrgItem> = listOf(
    SamitiOrgItem(
        username = "sanatan_seva_samiti",
        name = "सनातन सेवा समिति",
        logoFile = "sanatan-seva-samiti-20261204100857-47b997.webp",
        summary = "समिति की सभी सेवाओं और सेनाओं को जोड़ने वाला मुख्य संगठन।",
        goals = listOf(
            "सनातन मूल्यों का प्रसार",
            "सभी सेवाओं का समन्वय",
            "समाज को सेवा से जोड़ना"
        ),
        type = SamitiOrgType.MAIN,
        about = "सनातन सेवा समिति का भाव है कि धर्म केवल पूजा तक सीमित न रहे, वह सेवा और आचरण में भी दिखे। समिति अपनी सेवाओं और सेनाओं को एक सूत्र में जोड़ती है, ताकि शिक्षा, स्वास्थ्य, अन्न, जीव, प्रकृति और संस्कृति से जुड़े काम मिलकर आगे बढ़ें।",
        works = listOf(
            "सेवा प्रकल्पों की योजना और समन्वय",
            "धर्म व संस्कार के आयोजन",
            "स्वयंसेवकों को जोड़ना"
        ),
        howToJoin = "सदस्य बनें, समय दें या किसी एक सेवा की ज़िम्मेदारी लें।"
    ),
    SamitiOrgItem(
        username = "aanand_lahari",
        name = "आनंद लहरी",
        logoFile = "aanand-lahari-20261204102604-76c085.png",
        summary = "भक्ति, सत्संग और भजन से मन में आनंद जगाने का प्रकल्प।",
        goals = listOf(
            "भजन-कीर्तन व सत्संग",
            "आध्यात्मिक विचारों का प्रसार",
            "परिवारों को भक्ति से जोड़ना"
        ),
        about = "आनंद लहरी भक्ति के माध्यम से मन की शांति और आपसी प्रेम बढ़ाने का प्रकल्प है। भजन, कीर्तन और सत्संग लोगों को ईश्वर और परिवार से जुड़ने का अवसर देते हैं।",
        works = listOf(
            "साप्ताहिक भजन-सत्संग",
            "पर्वों पर संकीर्तन",
            "बच्चों को भजन सिखाना"
        ),
        howToJoin = "अपने मोहल्ले में सत्संग रखें या भजन मंडली से जुड़ें।"
    ),
    SamitiOrgItem(
        username = "saty-sanatan-marg",
        name = "सत्य सनातन मार्ग",
        logoFile = "saty-sanatan-marg-20261224030226-32ad55.jpg",
        summary = "सनातन धर्म के ज्ञान और जीवन-मूल्यों को सरल भाषा में पहुँचाने का मार्ग।",
        goals = listOf(
            "धर्मग्रंथों का सरल परिचय",
            "भ्रांतियाँ दूर करना",
            "सदाचार की प्रेरणा"
        ),
        about = "सत्य सनातन मार्ग का उद्देश्य धर्म को सही, सरल और आचरण योग्य रूप में समझाना है। सत्य, दया, संयम और कर्तव्य जैसे मूल्य रोज़ के जीवन में कैसे उतरें, यही इसकी दिशा है।",
        works = listOf(
            "धर्मग्रंथों पर चर्चा",
            "सरल लेख और संदेश",
            "युवाओं के प्रश्नों के उत्तर"
        ),
        howToJoin = "अच्छे विचार साझा करें और चर्चा सभाओं में भाग लें।"
    ),
    SamitiOrgItem(
        username = "Sanatan_dharma_aashram",
        name = "सनातन धर्म आश्रम",
        logoFile = "sanatan-dharma-aashram-20261204103121-7f493f.png",
        summary = "साधना, सत्संग और सेवा के लिए आश्रम का संकल्प।",
        goals = listOf(
            "साधना का शांत वातावरण",
            "संत-अतिथि सेवा",
            "धार्मिक आयोजन"
        ),
        about = "सनातन धर्म आश्रम साधना, अध्ययन और सेवा का केंद्र बनने का संकल्प है।",
        works = listOf(
            "नित्य पूजा और ध्यान",
            "साधना शिविर",
            "संत व अतिथि सेवा"
        ),
        howToJoin = "आश्रम सेवा में समय या आवश्यक सामग्री का सहयोग दें।"
    ),
    SamitiOrgItem(
        username = "Gurukulam",
        name = "श्री शिव शक्ति वैदिक गुरुकुलम्",
        logoFile = "shri-shiv-shakti-vaidic-gurukulam-20261224030142-309852.png",
        summary = "गुरु-शिष्य परंपरा से वेद और संस्कार की शिक्षा का लक्ष्य।",
        goals = listOf(
            "वेद व संस्कृत अध्ययन",
            "योग और अनुशासन",
            "आधुनिक विषयों से संतुलन"
        ),
        about = "श्री शिव शक्ति वैदिक गुरुकुलम् गुरु-शिष्य परंपरा को आगे बढ़ाने का प्रकल्प है। लक्ष्य है कि विद्यार्थी वेद, संस्कृत और संस्कार के साथ आज के ज़रूरी विषय भी सीखें।",
        works = listOf(
            "वेद पाठ व संस्कृत",
            "योग और प्राणायाम",
            "गणित, भाषा व कंप्यूटर की पढ़ाई"
        ),
        howToJoin = "पुस्तकें, भोजन या किसी विद्यार्थी की पढ़ाई में सहयोग करें।"
    ),
    SamitiOrgItem(
        username = "shiv_shakti-shiksha_kendra",
        name = "श्री शिव शक्ति वैदिक शिक्षा केंद्र",
        logoFile = "shri-shiv-shakti-shiksha-kendra-20261224030325-0f1489.png",
        summary = "बच्चों और युवाओं को संस्कारयुक्त शिक्षा देने का केंद्र।",
        goals = listOf(
            "संस्कार कक्षाएँ",
            "ज़रूरतमंद बच्चों को पढ़ाई में सहयोग",
            "चरित्र निर्माण"
        ),
        about = "श्री शिव शक्ति वैदिक शिक्षा केंद्र उन बच्चों और युवाओं के लिए है जिन्हें पढ़ाई और संस्कार में मार्गदर्शन चाहिए।",
        works = listOf(
            "शाम की संस्कार कक्षाएँ",
            "पढ़ाई में सहायता",
            "नैतिक शिक्षा"
        ),
        howToJoin = "सप्ताह में कुछ घंटे पढ़ाकर योगदान दें।"
    ),
    SamitiOrgItem(
        username = "prakriti_sanrakshan",
        name = "प्रकृति संरक्षण",
        logoFile = "prakriti-sanrakshan-20261224030102-af441e.jpg",
        summary = "धरती, जल और वृक्षों की रक्षा को धर्म का अंग मानने वाली सेवा।",
        goals = listOf(
            "वृक्षारोपण",
            "जल संरक्षण",
            "स्वच्छता अभियान"
        ),
        about = "प्रकृति संरक्षण श्रद्धा को ज़िम्मेदारी में बदलने का प्रयास है, ताकि आने वाली पीढ़ी को स्वच्छ जल और हवा मिले।",
        works = listOf(
            "पौधे लगाना और उनकी देखभाल",
            "जल बचाओ अभियान",
            "प्लास्टिक कम करने की पहल"
        ),
        howToJoin = "एक पौधा लगाएँ और उसकी ज़िम्मेदारी लें।"
    ),
    SamitiOrgItem(
        username = "Jeev_seva",
        name = "जीव सेवा",
        logoFile = "jeev-seva-20261224030033-cea71f.png",
        summary = "हर प्राणी में ईश्वर का अंश मानकर पशु-पक्षियों की सेवा।",
        goals = listOf(
            "चारा, दाना और पानी",
            "घायल पशुओं का उपचार",
            "जीवों के प्रति करुणा"
        ),
        about = "जीव सेवा का आधार यह भावना है कि हर प्राणी में ईश्वर का अंश है। बेज़ुबान पशु-पक्षियों की देखभाल करना हमारा कर्तव्य है।",
        works = listOf(
            "गौ सेवा और चारा",
            "पक्षियों के लिए दाना-पानी",
            "घायल पशुओं के उपचार में मदद"
        ),
        howToJoin = "घर के बाहर पानी का पात्र रखें और घायल जीव की सूचना दें।"
    ),
    SamitiOrgItem(
        username = "nishulk_swasthy_seva",
        name = "निःशुल्क स्वास्थ्य सेवा",
        logoFile = "nishulk-swasthya-seva-20261224025956-c5f253.png",
        summary = "ज़रूरतमंदों तक निःशुल्क स्वास्थ्य सहायता पहुँचाने का प्रयास।",
        goals = listOf(
            "स्वास्थ्य जाँच शिविर",
            "दवा व परामर्श सहयोग",
            "योग व स्वास्थ्य जागरूकता"
        ),
        about = "निःशुल्क स्वास्थ्य सेवा का लक्ष्य है कि पैसे की कमी के कारण कोई इलाज से दूर न रहे।",
        works = listOf(
            "स्वास्थ्य जाँच शिविर",
            "रक्तदान के लिए प्रेरणा",
            "स्वच्छता व पोषण जागरूकता"
        ),
        howToJoin = "योग्य स्वास्थ्यकर्मी या स्वयंसेवक के रूप में शिविर से जुड़ें।"
    ),
    SamitiOrgItem(
        username = "vriddhjan_seva",
        name = "वृद्धजन सेवा",
        logoFile = "vriddhjan-seva-20261224025919-c12594.jpg",
        summary = "बुज़ुर्गों को सम्मान, साथ और सहारा देने की सेवा।",
        goals = listOf(
            "भोजन व वस्त्र सहयोग",
            "स्वास्थ्य देखभाल",
            "सम्मान और अपनापन"
        ),
        about = "वृद्धजन हमारे अनुभव और संस्कार की धरोहर हैं। वृद्धजन सेवा का उद्देश्य अकेले या असहाय बुज़ुर्गों को सहारा, सम्मान और अपनापन देना है।",
        works = listOf(
            "हालचाल लेने के लिए भेंट",
            "भोजन, वस्त्र व कंबल",
            "अस्पताल ले जाने में मदद"
        ),
        howToJoin = "किसी बुज़ुर्ग के साथ नियमित समय बिताएँ।"
    ),
    SamitiOrgItem(
        username = "sanatan_raksha_sena",
        name = "राष्ट्रीय सनातन रक्षा सेना",
        logoFile = "samiti-20261224025754-fb659e.png",
        summary = "संगठित, अनुशासित और कानून के दायरे में धर्म-संस्कृति की रक्षा।",
        goals = listOf(
            "युवाओं का संगठन",
            "धरोहरों का संरक्षण",
            "आपदा में सहायता"
        ),
        about = "राष्ट्रीय सनातन रक्षा सेना युवाओं को अनुशासन और सेवा के साथ संगठित करने का प्रकल्प है। धर्म, संस्कृति और धरोहर का संरक्षण संविधान और कानून के दायरे में शांतिपूर्ण तरीके से करना इसकी दिशा है।",
        works = listOf(
            "मंदिर व धरोहर की देखभाल",
            "आयोजनों में व्यवस्था",
            "आपदा राहत"
        ),
        howToJoin = "शांतिपूर्ण सामाजिक सेवा के स्वयंसेवक के रूप में जुड़ें।",
        type = SamitiOrgType.SENA
    ),
    SamitiOrgItem(
        username = "bhawani_sena",
        name = "भवानी सेना",
        logoFile = "bhawani-sena-20261204105217-4c5cc1.png",
        summary = "मातृशक्ति के सम्मान, सुरक्षा और सशक्तिकरण की सेना।",
        goals = listOf(
            "आत्मविश्वास व जागरूकता",
            "महिला शिक्षा व स्वावलंबन",
            "संस्कार और नेतृत्व"
        ),
        about = "भवानी सेना महिलाओं को आत्मविश्वास और स्वावलंबन की ओर बढ़ाने तथा समाज में मातृशक्ति का सम्मान स्थापित करने के लिए है।",
        works = listOf(
            "महिला शिक्षा व कौशल मार्गदर्शन",
            "स्वास्थ्य जागरूकता",
            "नेतृत्व विकास"
        ),
        howToJoin = "महिला शिक्षा और स्वावलंबन के कार्यक्रमों से जुड़ें।",
        type = SamitiOrgType.SENA
    ),
    SamitiOrgItem(
        username = "sant_sena",
        name = "संत सेना",
        logoFile = "sant-sena-20261204105606-47eb8a.png",
        summary = "संतों को जोड़कर समाज को मार्गदर्शन देने वाली सेना।",
        goals = listOf(
            "संत सेवा व सम्मान",
            "धर्म प्रचार यात्राएँ",
            "सामाजिक सद्भाव"
        ),
        about = "संत सेना संतों और भक्तों को जोड़कर धर्मज्ञान और आपसी सद्भाव का संदेश समाज तक पहुँचाने का लक्ष्य रखती है।",
        works = listOf(
            "संत समागम",
            "धर्म जागरण कार्यक्रम",
            "सामाजिक सद्भाव के संदेश"
        ),
        howToJoin = "संत सेवा करें या आयोजन में सहयोग दें।",
        type = SamitiOrgType.SENA
    ),
    SamitiOrgItem(
        username = "ved_sena",
        name = "वेद सेना",
        logoFile = "ved-sena-20261204105703-5cbc35.png",
        summary = "वैदिक ज्ञान को घर-घर पहुँचाने वाली सेना।",
        goals = listOf(
            "वेद पाठ व यज्ञ",
            "वैदिक विद्वानों का सहयोग",
            "युवाओं में वेद जागरूकता"
        ),
        about = "वेद सेना का उद्देश्य वेदों के प्रति रुचि जगाना, पाठ की परंपरा को जीवित रखना और विद्वानों का सम्मान करना है।",
        works = listOf(
            "सामूहिक वेद पाठ",
            "वैदिक परिचय कक्षाएँ",
            "विद्वानों का सम्मान"
        ),
        howToJoin = "वेद अध्ययन कार्यक्रमों में भाग लें।",
        type = SamitiOrgType.SENA
    ),
    SamitiOrgItem(
        username = "niraashrit_jan_seva",
        name = "निराश्रित जन सेवा",
        logoFile = "niraashrit-jan-seva-20261224030627-c2733e.png",
        summary = "जिनका कोई सहारा नहीं, उनके लिए भोजन और आश्रय की सेवा।",
        goals = listOf(
            "अन्न व वस्त्र वितरण",
            "आश्रय दिलाने में सहयोग",
            "पुनर्वास का प्रयास"
        ),
        about = "निराश्रित जन सेवा उन लोगों के साथ खड़े होने का संकल्प है जिनके पास घर, परिवार या आय का सहारा नहीं है।",
        works = listOf(
            "अन्न व वस्त्र वितरण",
            "सर्दी में कंबल",
            "आश्रय और सरकारी योजनाओं तक पहुँचाने में मदद"
        ),
        howToJoin = "साफ़ कपड़े या अन्न दान करके सहयोग दें।"
    )
)

fun SamitiOrgItem.matchesSearch(rawQuery: String): Boolean {
    val q = rawQuery.trim().lowercase()
    if (q.isEmpty()) return true
    val combined = buildString {
        append(name).append(' ')
        append(summary).append(' ')
        append(about).append(' ')
        append(howToJoin).append(' ')
        append(username).append(' ')
        goals.forEach { append(it).append(' ') }
        works.forEach { append(it).append(' ') }
    }.lowercase()
    return combined.contains(q)
}
