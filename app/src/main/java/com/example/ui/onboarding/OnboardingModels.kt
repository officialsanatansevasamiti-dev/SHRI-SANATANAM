package com.example.ui.onboarding

enum class AppLanguage {
    HI,
    EN
}

object OnboardingAssets {
    const val CIRCULAR_LOGO_URL = "https://shrisanatanam.com/shri-sanatanam-logo.png"
    const val SQUARE_LOGO_URL = "https://shrisanatanam.com/shri-sanatanam-logo.png"
    const val MAIYA_IMAGE_URL = "https://shrisanatanam.com/maiya.png"
    const val GURU_IMAGE_URL = "https://shrisanatanam.com/guru.png"
    const val SAMITI_IMAGE_URL = "https://shrisanatanam.com/sanatansevasamiti/sanatansevasamiti.png"
    const val LOGIN_REDIRECT_URL = "https://shrisanatanam.com/login.php"
}

data class BilingualText(
    val hi: String,
    val en: String
) {
    fun get(language: AppLanguage): String = when (language) {
        AppLanguage.HI -> hi
        AppLanguage.EN -> en
    }
}

object OnboardingCopy {
    const val BRAND_TITLE = "SHRI SANATANAM"
    const val ORG_NAME = "Sanatan Seva Samiti"
    const val MOTTO_EN = "The Eternal Path of Sanatan"
    const val MOTTO_HI = "सनातन का शाश्वत मार्ग"

    const val STEP1_SUBTITLE_HI = "अपनी पसंदीदा भाषा चुनें"
    const val STEP1_SUBTITLE_EN = "Choose your preferred language"

    const val HINDI_CARD_TITLE = "हिंदी (Hindi)"
    const val HINDI_CARD_DESC = "सनातन का शाश्वत मार्ग"
    const val ENGLISH_CARD_TITLE = "English"
    const val ENGLISH_CARD_DESC = "The Eternal Path of Sanatan"

    // Step 2: श्री सनातनम एवं राजराजेश्वरी माँ काली
    val step2Title = BilingualText(
        hi = "आपका श्री सनातनम में बहुत-बहुत स्वागत है",
        en = "Heartiest Welcome to Shri Sanatanam"
    )
    val step2Sub = BilingualText(
        hi = "सनातन का शाश्वत मार्ग",
        en = "The Eternal Path of Sanatan"
    )
    val step2Body = BilingualText(
        hi = "इस पावन मंच पर आपका हार्दिक वंदन एवं अभिनंदन है। आइए, सनातन संस्कृति के इस शाश्वत मार्ग से जुड़े रहें और धर्म, आस्था व आध्यात्म के पथ पर निरंतर आगे बढ़ते रहें।",
        en = "We offer our warmest reverence and greetings on this sacred platform. Stay united with the eternal path of Sanatan culture and keep advancing on the luminous journey of Dharma, faith, and spirituality."
    )
    val step2QuoteTitle = BilingualText(
        hi = "राजराजेश्वरी माँ काली की कृपा: ",
        en = "Grace of Rajarajeshwari Maa Kali: "
    )
    val step2QuoteBody = BilingualText(
        hi = "माँ जगत जननी राजराजेश्वरी माँ काली की असीम कृपा से ही संपूर्ण सृष्टि और जीवन संचालित है। माँ सबकी हैं—यह किसी एक व्यक्ति के भाव तक सीमित नहीं, बल्कि हर भक्त, हर जीव और संपूर्ण मानवता के सामूहिक भाव व श्रद्धा से ही माँ की कृपा का भाव पूर्ण होता है।",
        en = "The entire cosmos and life thrive solely by the boundless grace of the Universal Mother, Rajarajeshwari Maa Kali. Maa belongs to all—Her grace is not confined to one individual's devotion, but reaches fullness through the collective faith and reverence of every soul and all humanity."
    )

    // Step 3: पूज्य सद्गुरुदेव स्वामी सच्चिदानंद जी महाराज
    val step3Name = BilingualText(
        hi = "अनंत श्री विभूषित पूज्य सच्चिदानंद आचार्य आनंद पीठाधीश्वर पूज्य सद्गुरुदेव स्वामी सच्चिदानंद जी महाराज",
        en = "Anant Shri Vibhushit Pujya Sachchidanand Acharya Anand Peethadhishwar Pujya Sadgurudev Swami Sachchidanand Ji Maharaj"
    )
    val step3Role = BilingualText(
        hi = "फाउंडर एंड नेशनल प्रेसिडेंट ऑफ सनातन सेवा समिति",
        en = "Founder & National President of Sanatan Seva Samiti"
    )
    val step3MsgTitle = BilingualText(
        hi = "पूज्य महाराज जी का पावन संदेश:",
        en = "Sacred Blessings from Maharaj Ji:"
    )
    val step3MsgBody = BilingualText(
        hi = "“हमारा परम उद्देश्य श्री सनातन धर्म के शाश्वत संदेश, ज्ञान और संस्कारों को जन-जन तक—हर व्यक्ति तक पहुँचाना है। श्री सनातनम के इस पावन मंच पर आपके आगमन पर महाराज जी की ओर से आपका हार्दिक स्वागत एवं शुभाशीर्वाद है।”",
        en = "“Our supreme mission is to carry the eternal message, wisdom, and sacred values of Shri Sanatan Dharma to every individual across humanity. On your arrival at Shri Sanatanam, Maharaj Ji extends a heartfelt welcome and abundant blessings.”"
    )

    // Step 4: सनातन सेवा समिति
    val step4Title = BilingualText(
        hi = "सनातन सेवा समिति में स्वागतम्",
        en = "Welcome to Sanatan Seva Samiti"
    )
    val step4Sub = BilingualText(
        hi = "धर्म • संस्कृति • संस्कार • समाजसेवा",
        en = "Dharma • Culture • Sanskar • Social Service"
    )
    val step4Body = BilingualText(
        hi = "धर्म, संस्कृति, संस्कार और समाजसेवा के पावन उद्देश्य से जुड़ें। आइए, सेवा और सद्भाव के इस अभियान में अपनी सहभागिता सुनिश्चित करें।",
        en = "Join the sacred mission of Dharma, culture, values, and social service. Come, ensure your active participation in this noble campaign of service and harmony."
    )

    val btnNext = BilingualText(
        hi = "आगे बढ़ें",
        en = "Continue"
    )
    val btnFinish = BilingualText(
        hi = "प्रवेश करें (Login)",
        en = "Proceed to Login"
    )
    val langBadge = BilingualText(
        hi = "हिंदी",
        en = "ENG"
    )
}
