# Shri Sanatanam — Google Play Console Wallet & App Clarification

- **App Name:** Shri Sanatanam
- **Package Name (Application ID):** `com.shrisanatanam.app`
- **Website:** https://shrisanatanam.com
- **Primary Category:** Books & Reference / Lifestyle / Social (Devotional & Community Platform)

## 1. What Shri Sanatanam Provides
Shri Sanatanam is a Sanatan Dharma devotional, knowledge, and community platform offering:
- **Granthalay:** Scriptures, spiritual books, and reading tools
- **Sangam Feed:** Community posts, discussions, and spiritual sharing
- **Vedic Astrology:** General astrological guidance and Kundali reference topics
- **User Account & Profile:** Member onboarding, profile editing, and account deletion (`https://shrisanatanam.com/delete.php`)

## 2. Services This App Does **NOT** Provide
- **No Banking, Lending, or Credit Services** (no loans, EMI, credit scoring, or bank accounts)
- **No Stock Trading, Investment Funds, or Financial Advice**
- **No Cryptocurrency Wallets or Exchanges**
- **No VPN Service** (`VpnService` / `BIND_VPN_SERVICE` is not used anywhere in the manifest or code)
- **No Government Agency Services** ("Government Job" inside Vedic Astrology is strictly a general horoscopic question topic)
- **No Medical or Clinical Health Services** ("Health & Wellbeing" inside Vedic Astrology is strictly a general horoscopic question topic)

## 3. Accurate Description of the Shri Sanatanam Wallet (`InrWalletScreen`)
The app retains the existing INR Wallet synced with the web portal (`https://shrisanatanam.com/portal/inr-wallet.php`).

- **Intended Purpose:** Platform-level wallet strictly for accessing Shri Sanatanam memberships, Vedic astrology services, and planned future e-commerce offerings on the platform.
- **Actual Current Functionality (Disclosed Honestly):** Users can currently submit voluntary top-up requests via UPI QR with a UTR/Transaction ID (`+ Add Money`) and submit voluntary withdrawal requests via mobile number or UPI ID (`- Withdraw Money`). Transaction history and status are fetched from the portal backend.
- **In-App Notice:** A bilingual (Hindi & English) **Wallet Purpose & Clarification** card is displayed directly on the wallet screen explaining that this is not a banking, lending, investment, or cryptocurrency service.

## 4. Important Google Play Policy Compliance Notes
Because Google Play's **Play Console Requirements Policy** (effective August 31, 2024) evaluates actual functionality — not only written disclaimers — please review these points before submitting:

1. **Personal vs. Organization Developer Account:**
   - Having live **UPI top-up + cash/UPI withdrawal** features can continue to trigger Google Play's **Financial Products & Services** requirement (which mandates a verified **Organization** developer account with a D-U-N-S number).
   - If the appeal/resubmission on a Personal account is rejected again, either:
     - **Option A:** Register/verify an **Organization** developer account (e.g., for a registered Trust / Society / Company) and transfer `com.shrisanatanam.app`, OR
     - **Option B:** Keep the website portal untouched and disable/hide the **Withdraw Money (UPI cash-out)** or wallet UI inside the Android app until the Organization account is verified.
2. **Accurate Play Console Declarations:**
   - Never misrepresent live UPI/INR balance top-ups or withdrawals as "fake" or "non-real money" in an appeal or declaration, as misrepresentation can lead to permanent account suspension.
   - Keep **VPN**, **Government**, and **Health** declarations set accurately to **No**, and choose an accurate non-finance app category.
3. **Google Play Billing Consideration:**
   - When introducing paid digital memberships or digital astrology services inside the Android app, review Google Play's **Payments Policy** to ensure digital goods/services use Google Play Billing where required (physical e-commerce goods and qualifying in-person services are handled differently).
