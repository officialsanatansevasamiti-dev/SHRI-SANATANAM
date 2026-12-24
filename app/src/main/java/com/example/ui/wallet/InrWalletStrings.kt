package com.example.ui.wallet

import com.example.data.WalletTxKind
import com.example.data.WalletTxStatus
import com.example.ui.onboarding.AppLanguage

data class InrWalletStrings(
    val screenTitle: String,
    val liveWallet: String,
    val liveBadge: String,
    val availableBalanceHint: String,
    val addMoneyButton: String,
    val withdrawMoneyButton: String,
    val addPanelTitle: String,
    val stepLabel: (Int) -> String,
    val enterAmountLabel: String,
    val enterAmountPlaceholder: String,
    val enterBankingNameLabel: String,
    val enterBankingNamePlaceholder: String,
    val proceedToPay: String,
    val upiQrTitle: String,
    val upiQrInstruction: (String) -> String,
    val qrLoadHint: String,
    val backButton: String,
    val nextStepButton: String,
    val enterTxIdLabel: String,
    val enterTxIdPlaceholder: String,
    val agreeAddText: String,
    val submitRequestButton: String,
    val withdrawPanelTitle: String,
    val enterMobileOrUpiLabel: String,
    val enterMobileOrUpiPlaceholder: String,
    val agreeWithdrawText: String,
    val submitWithdrawButton: String,
    val txHistoryTitle: String,
    val emptyTxHistory: String,
    val viewReceipt: String,
    val txAddedLabel: String,
    val txWithdrawnLabel: String,
    val statusPending: String,
    val statusApproved: String,
    val statusRejected: String,
    val statusFailed: String,
    val errInvalidAmountMin1: String,
    val errBankingNameRequired: String,
    val errTxIdRequired: String,
    val errAgreeAddRequired: String,
    val errWithdrawExceedsBalance: (String) -> String,
    val errMobileOrUpiRequired: String,
    val errAgreeWithdrawRequired: String,
    val submittingLabel: String,
    val filterAll: String,
    val filterCredit: String,
    val filterDebit: String,
    val filterPending: String,
    val filterApproved: String,
    val filterRejectedFailed: String,
    val emptyFilteredTxHistory: String,
    val walletPurposeBadge: String,
    val walletPurposeTitle: String,
    val walletPurposeBody: String
) {
    fun statusText(status: WalletTxStatus): String = when (status) {
        WalletTxStatus.PENDING -> statusPending
        WalletTxStatus.APPROVED -> statusApproved
        WalletTxStatus.REJECTED -> statusRejected
        WalletTxStatus.FAILED -> statusFailed
    }

    fun filterLabel(filter: WalletTxFilter): String = when (filter) {
        WalletTxFilter.ALL -> filterAll
        WalletTxFilter.CREDIT -> filterCredit
        WalletTxFilter.DEBIT -> filterDebit
        WalletTxFilter.PENDING -> filterPending
        WalletTxFilter.APPROVED -> filterApproved
        WalletTxFilter.REJECTED_FAILED -> filterRejectedFailed
    }

    fun txLabel(kind: WalletTxKind, customLabel: String): String = when (kind) {
        WalletTxKind.ADD_MONEY -> txAddedLabel
        WalletTxKind.WITHDRAW_UPI -> txWithdrawnLabel
        WalletTxKind.OTHER -> customLabel.ifBlank { txAddedLabel }
    }

    companion object {
        fun forLanguage(language: AppLanguage): InrWalletStrings {
            return if (language == AppLanguage.HI) HI else EN
        }

        val HI = InrWalletStrings(
            screenTitle = "INR वॉलेट",
            liveWallet = "लाइव वॉलेट",
            liveBadge = "सक्रिय",
            availableBalanceHint = "उपलब्ध वॉलेट बैलेंस",
            addMoneyButton = "+ राशि जोड़ें",
            withdrawMoneyButton = "- राशि निकालें",
            addPanelTitle = "वॉलेट में राशि जोड़ें",
            stepLabel = { step -> "चरण $step / 3" },
            enterAmountLabel = "राशि दर्ज करें (₹)",
            enterAmountPlaceholder = "उदा. 100 (न्यूनतम ₹1)",
            enterBankingNameLabel = "बैंकिंग नाम दर्ज करें",
            enterBankingNamePlaceholder = "बैंक खाते / UPI में दर्ज नाम",
            proceedToPay = "भुगतान के लिए आगे बढ़ें",
            upiQrTitle = "यूपीआई क्यूआर भुगतान",
            upiQrInstruction = { amt ->
                "कृपया नीचे दिए गए क्यूआर कोड पर अपनी इच्छानुसार ₹$amt का भुगतान करें और भुगतान पूरा होने के बाद अगले चरण में ट्रांजेक्शन आईडी दर्ज करें।"
            },
            qrLoadHint = "आधिकारिक श्री सनातनम् UPI QR कोड",
            backButton = "वापस जाएं",
            nextStepButton = "अगला चरण",
            enterTxIdLabel = "ट्रांजेक्शन आईडी दर्ज करें",
            enterTxIdPlaceholder = "UTR / UPI Transaction ID दर्ज करें",
            agreeAddText = "मैं श्री सनातनम में पैसा अपनी मर्जी से भेज रहा हूँ, इसमें मुझे कोई आपत्ति नहीं है। मैंने नियम एवं शर्तें अच्छे से समझ ली हैं।",
            submitRequestButton = "अनुरोध भेजें",
            withdrawPanelTitle = "राशि निकासी अनुरोध",
            enterMobileOrUpiLabel = "बैंकिंग मोबाइल नंबर या यूपीआई आईडी दर्ज करें",
            enterMobileOrUpiPlaceholder = "उदा. 98XXXXXXXX या name@upi",
            agreeWithdrawText = "मैं यह निकासी अपनी इच्छा से कर रहा हूँ। इसके बाद किसी भी प्रकार की जिम्मेदारी या भार के लिए समिति की कोई जिम्मेदारी नहीं होगी।",
            submitWithdrawButton = "निकासी अनुरोध भेजें",
            txHistoryTitle = "लेन-देन विवरण",
            emptyTxHistory = "अभी तक कोई लेन-देन दर्ज नहीं है।",
            viewReceipt = "रसीद देखें",
            txAddedLabel = "आपके द्वारा जोड़ी गई राशि",
            txWithdrawnLabel = "आपके द्वारा निकाली गई राशि (यूपीआई)",
            statusPending = "प्रतीक्षाधीन",
            statusApproved = "स्वीकृत",
            statusRejected = "अस्वीकृत",
            statusFailed = "असफल",
            errInvalidAmountMin1 = "कृपया कम से कम ₹1 की मान्य राशि दर्ज करें।",
            errBankingNameRequired = "कृपया अपना बैंकिंग नाम दर्ज करें।",
            errTxIdRequired = "कृपया मान्य ट्रांजेक्शन आईडी (UTR / Ref No.) दर्ज करें।",
            errAgreeAddRequired = "कृपया सहमति चेकबॉक्स चुनें।",
            errWithdrawExceedsBalance = { bal ->
                "निकासी राशि उपलब्ध बैलेंस (₹$bal) से अधिक नहीं हो सकती।"
            },
            errMobileOrUpiRequired = "कृपया बैंकिंग मोबाइल नंबर या यूपीआई आईडी दर्ज करें।",
            errAgreeWithdrawRequired = "कृपया निकासी सहमति चेकबॉक्स चुनें।",
            submittingLabel = "अनुरोध भेजा जा रहा है...",
            filterAll = "सभी",
            filterCredit = "जमा (+)",
            filterDebit = "निकासी (-)",
            filterPending = "प्रतीक्षाधीन",
            filterApproved = "स्वीकृत",
            filterRejectedFailed = "अस्वीकृत / असफल",
            emptyFilteredTxHistory = "इस फ़िल्टर में कोई लेन-देन नहीं है।",
            walletPurposeBadge = "बैंकिंग / लोन / निवेश सेवा नहीं",
            walletPurposeTitle = "वॉलेट का उद्देश्य एवं स्पष्टीकरण",
            walletPurposeBody = "यह कोई बैंकिंग, लोन, स्टॉक ट्रेडिंग, निवेश या क्रिप्टो वॉलेट नहीं है। श्री सनातनम् वॉलेट केवल इस प्लेटफ़ॉर्म के भीतर सदस्यता (Membership), ज्योतिष सेवाओं और भविष्य में आने वाली ई-कॉमर्स सेवाओं के उपयोग के लिए रखा गया है। सभी अनुरोध केवल उपयोगकर्ता की अपनी इच्छा से किए जाते हैं।"
        )

        val EN = InrWalletStrings(
            screenTitle = "INR Wallet",
            liveWallet = "Live Wallet",
            liveBadge = "Live",
            availableBalanceHint = "Available Wallet Balance",
            addMoneyButton = "+ Add Money",
            withdrawMoneyButton = "- Withdraw Money",
            addPanelTitle = "Add Money to Wallet",
            stepLabel = { step -> "Step $step of 3" },
            enterAmountLabel = "Enter Amount (₹)",
            enterAmountPlaceholder = "e.g. 100 (Minimum ₹1)",
            enterBankingNameLabel = "Enter Banking Name",
            enterBankingNamePlaceholder = "Account holder / UPI name",
            proceedToPay = "Proceed to Pay",
            upiQrTitle = "UPI QR Payment",
            upiQrInstruction = { amt ->
                "Pay your chosen amount (₹$amt) on the QR code below, then enter the Transaction ID after payment."
            },
            qrLoadHint = "Official Shri Sanatanam UPI QR Code",
            backButton = "Back",
            nextStepButton = "Next Step",
            enterTxIdLabel = "Enter Transaction ID",
            enterTxIdPlaceholder = "Enter UTR / UPI Transaction ID",
            agreeAddText = "I am sending money to Shri Sanatanam of my own free will, I have no objection to this, and I have clearly understood the terms and conditions.",
            submitRequestButton = "Submit Request",
            withdrawPanelTitle = "Withdraw Money Request",
            enterMobileOrUpiLabel = "Enter Banking Mobile Number or UPI ID",
            enterMobileOrUpiPlaceholder = "e.g. 98XXXXXXXX or name@upi",
            agreeWithdrawText = "I am initiating this withdrawal of my own free will, and the Samiti shall bear no responsibility or liability for any subsequent obligation or burden.",
            submitWithdrawButton = "Submit Withdrawal",
            txHistoryTitle = "Transaction History",
            emptyTxHistory = "No transactions recorded yet.",
            viewReceipt = "View Receipt",
            txAddedLabel = "Amount Added by You",
            txWithdrawnLabel = "Amount Withdrawn by You (UPI)",
            statusPending = "Pending",
            statusApproved = "Approved",
            statusRejected = "Rejected",
            statusFailed = "Failed",
            errInvalidAmountMin1 = "Please enter a valid amount of at least ₹1.",
            errBankingNameRequired = "Please enter your banking name.",
            errTxIdRequired = "Please enter a valid Transaction ID (UTR / Ref No.).",
            errAgreeAddRequired = "Please check the consent agreement box.",
            errWithdrawExceedsBalance = { bal ->
                "Withdrawal amount cannot exceed available balance (₹$bal)."
            },
            errMobileOrUpiRequired = "Please enter your banking mobile number or UPI ID.",
            errAgreeWithdrawRequired = "Please check the withdrawal agreement box.",
            submittingLabel = "Submitting request...",
            filterAll = "All",
            filterCredit = "Added (+)",
            filterDebit = "Withdrawn (-)",
            filterPending = "Pending",
            filterApproved = "Approved",
            filterRejectedFailed = "Rejected / Failed",
            emptyFilteredTxHistory = "No transactions match this filter.",
            walletPurposeBadge = "Not a banking / loan / investment service",
            walletPurposeTitle = "Wallet Purpose & Clarification",
            walletPurposeBody = "This is not a banking, lending, stock trading, investment, or cryptocurrency wallet. The Shri Sanatanam Wallet is intended solely for platform memberships, Vedic astrology services, and future e-commerce offerings within Shri Sanatanam. All requests are strictly voluntary and user-initiated."
        )
    }
}
