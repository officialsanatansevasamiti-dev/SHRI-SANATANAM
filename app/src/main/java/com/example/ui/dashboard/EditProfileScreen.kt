package com.example.ui.dashboard

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DashboardProfile
import com.example.data.EditDistrictItem
import com.example.data.EditProfileFormData
import com.example.data.EditProfileRepository
import com.example.data.EditProfileSavePayload
import com.example.data.PortalUrls
import com.example.data.sanitizeUsername
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.RegistrationImageHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private enum class EditImageTarget { PROFILE, COVER, AADHAAR_FRONT, AADHAAR_BACK }

/**
 * Full VIP Profile Edit screen mirroring https://shrisanatanam.com/portal/edit.php.
 * Uses Android Photo Picker (zero storage permission) and WebP auto-compression.
 * Intentionally ad-free.
 */
@Composable
fun EditProfileScreen(
    profile: DashboardProfile,
    onBackClick: () -> Unit,
    onProfileSaved: (DashboardProfile) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    autoLoadPage: Boolean = true
) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }
    val repository = remember(context) { EditProfileRepository(context) }

    val seedData = remember(profile) { EditProfileFormData.fromDashboardProfile(profile) }

    var isLoadingPage by remember { mutableStateOf(autoLoadPage) }
    var isSaving by remember { mutableStateOf(false) }
    var isUpdatingPass by remember { mutableStateOf(false) }
    var isMember by remember { mutableStateOf(seedData.isMember) }
    var identity by remember { mutableStateOf(seedData.identity) }
    var planCode by remember { mutableStateOf(seedData.planCode) }
    var planPrice by remember { mutableStateOf(seedData.planPrice) }
    var planTitle by remember { mutableStateOf(seedData.planTitle) }

    var fullName by rememberSaveable { mutableStateOf(seedData.fullName) }
    var username by rememberSaveable { mutableStateOf(seedData.username) }
    var initialUsername by rememberSaveable { mutableStateOf(seedData.username) }
    var usernameBadgeText by remember { mutableStateOf("✓ Available") }
    var usernameAvailable by remember { mutableStateOf(true) }

    var contactNumber by rememberSaveable { mutableStateOf(seedData.contactNumber) }
    var mobileNumber by rememberSaveable { mutableStateOf(seedData.mobileNumber) }
    var whatsappNumber by rememberSaveable { mutableStateOf(seedData.whatsappNumber) }
    var bio by rememberSaveable { mutableStateOf(seedData.bio) }

    var initialEmail by rememberSaveable { mutableStateOf(seedData.email.trim().lowercase()) }
    var email by rememberSaveable { mutableStateOf(seedData.email.trim().lowercase()) }
    var emailVerified by remember { mutableStateOf(seedData.emailVerified) }
    var emailVerifiedForNew by remember { mutableStateOf(false) }
    var showOtpBox by remember { mutableStateOf(false) }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var isOtpBusy by remember { mutableStateOf(false) }

    var gender by rememberSaveable { mutableStateOf(seedData.gender) }
    var dateOfBirth by rememberSaveable { mutableStateOf(seedData.dateOfBirth) }

    var districtQuery by rememberSaveable { mutableStateOf(seedData.district) }
    var selectedDistrict by rememberSaveable { mutableStateOf(seedData.district) }
    var selectedState by rememberSaveable { mutableStateOf(seedData.state) }
    var selectedCountry by rememberSaveable { mutableStateOf(seedData.country) }
    var districtResults by remember { mutableStateOf<List<EditDistrictItem>>(emptyList()) }
    var showDistrictDropdown by remember { mutableStateOf(false) }
    var suppressDistrictSearch by remember { mutableStateOf(true) }

    var fullAddress by rememberSaveable { mutableStateOf(seedData.fullAddress) }
    var aadhaarNumber by rememberSaveable { mutableStateOf(seedData.aadhaarNumber) }

    var coverUrl by remember { mutableStateOf(seedData.coverUrl) }
    var profileUrl by remember { mutableStateOf(seedData.profileUrl) }
    var aadhaarFrontUrl by remember { mutableStateOf(seedData.aadhaarFrontUrl) }
    var aadhaarBackUrl by remember { mutableStateOf(seedData.aadhaarBackUrl) }

    var localProfilePath by remember { mutableStateOf("") }
    var localCoverPath by remember { mutableStateOf("") }
    var localAadFrontPath by remember { mutableStateOf("") }
    var localAadBackPath by remember { mutableStateOf("") }
    var profileDataUrl by remember { mutableStateOf("") }
    var coverDataUrl by remember { mutableStateOf("") }
    var aadFrontDataUrl by remember { mutableStateOf("") }
    var aadBackDataUrl by remember { mutableStateOf("") }

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showForgotNotice by remember { mutableStateOf(false) }

    var activeImageTarget by remember { mutableStateOf(EditImageTarget.PROFILE) }

    val showToast: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val openUpgradePage: () -> Unit = {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PortalUrls.UPGRADE_SAMITI))
            context.startActivity(intent)
        }.onFailure {
            showToast("वेब पेज खुल नहीं सका: ${PortalUrls.UPGRADE_SAMITI}")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val target = activeImageTarget
        scope.launch {
            val bitmap = RegistrationImageHelper.decodeOrientedBitmap(context, uri, maxDim = 1600)
            if (bitmap == null) {
                showToast("फ़ोटो पढ़ने में समस्या आई।")
                return@launch
            }
            val (aspect, outW, outH, prefix) = when (target) {
                EditImageTarget.PROFILE -> Quadruple(1f, 400, 400, "edit_dp")
                EditImageTarget.COVER -> Quadruple(16f / 9f, 640, 360, "edit_cover")
                EditImageTarget.AADHAAR_FRONT -> Quadruple(85.6f / 54f, 640, 404, "edit_aad_front")
                EditImageTarget.AADHAAR_BACK -> Quadruple(85.6f / 54f, 640, 404, "edit_aad_back")
            }
            val asset = RegistrationImageHelper.cropAndCompressWebp(
                context = context,
                sourceBitmap = bitmap,
                targetAspect = aspect,
                scale = 1f,
                offsetFractionX = 0f,
                offsetFractionY = 0f,
                outputWidth = outW,
                outputHeight = outH,
                filePrefix = prefix,
                maxBytes = 35 * 1024
            )
            bitmap.recycle()
            if (asset == null) {
                showToast("फ़ोटो तैयार करने में समस्या आई।")
                return@launch
            }
            val dataUrl = RegistrationImageHelper.encodeWebpFileToDataUrl(asset.filePath)
            when (target) {
                EditImageTarget.PROFILE -> { localProfilePath = asset.filePath; profileDataUrl = dataUrl }
                EditImageTarget.COVER -> { localCoverPath = asset.filePath; coverDataUrl = dataUrl }
                EditImageTarget.AADHAAR_FRONT -> { localAadFrontPath = asset.filePath; aadFrontDataUrl = dataUrl }
                EditImageTarget.AADHAAR_BACK -> { localAadBackPath = asset.filePath; aadBackDataUrl = dataUrl }
            }
            showToast("फ़ोटो तैयार हो गई (Save पर क्लिक करें)")
        }
    }

    val launchPicker: (EditImageTarget) -> Unit = { target ->
        activeImageTarget = target
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // Load live edit.php values
    LaunchedEffect(autoLoadPage) {
        if (!autoLoadPage) return@LaunchedEffect
        isLoadingPage = true
        repository.loadEditProfile(profile).onSuccess { data ->
            fullName = data.fullName
            username = data.username
            initialUsername = data.username
            identity = data.identity
            contactNumber = data.contactNumber
            mobileNumber = data.mobileNumber
            whatsappNumber = data.whatsappNumber
            bio = data.bio
            email = data.email
            initialEmail = data.email
            emailVerified = data.emailVerified
            gender = data.gender
            dateOfBirth = data.dateOfBirth
            suppressDistrictSearch = true
            districtQuery = data.district
            selectedDistrict = data.district
            selectedState = data.state
            selectedCountry = data.country
            fullAddress = data.fullAddress
            aadhaarNumber = data.aadhaarNumber
            profileUrl = data.profileUrl
            coverUrl = data.coverUrl
            aadhaarFrontUrl = data.aadhaarFrontUrl
            aadhaarBackUrl = data.aadhaarBackUrl
            isMember = data.isMember
            planCode = data.planCode
            planPrice = data.planPrice
            planTitle = data.planTitle
        }.onFailure { err ->
            if (err.message == "SESSION_EXPIRED") {
                showToast("Session समाप्त हो गया है, कृपया दोबारा लॉगिन करें।")
                onSessionExpired()
            } else {
                showToast("प्रोफ़ाइल जानकारी लोड करने में समस्या आई।")
            }
        }
        isLoadingPage = false
    }

    // Debounced username availability check
    LaunchedEffect(username, initialUsername, autoLoadPage) {
        if (!autoLoadPage) return@LaunchedEffect
        val clean = sanitizeUsername(username)
        if (clean.length < 3) {
            usernameAvailable = false
            usernameBadgeText = "(Min 3)"
            return@LaunchedEffect
        }
        if (clean == sanitizeUsername(initialUsername)) {
            usernameAvailable = true
            usernameBadgeText = "✓ Available"
            return@LaunchedEffect
        }
        usernameBadgeText = "Checking…"
        delay(260)
        val res = repository.checkUsername(clean)
        usernameAvailable = res.ok
        usernameBadgeText = if (res.ok) "✓ Available" else "✕ Taken"
    }

    // Debounced district autocomplete
    LaunchedEffect(districtQuery, autoLoadPage) {
        if (!autoLoadPage) return@LaunchedEffect
        if (suppressDistrictSearch) {
            suppressDistrictSearch = false
            return@LaunchedEffect
        }
        val q = districtQuery.trim()
        if (q.length < 2) {
            districtResults = emptyList()
            showDistrictDropdown = false
            return@LaunchedEffect
        }
        delay(250)
        val list = repository.searchDistricts(q)
        districtResults = list
        showDistrictDropdown = true
    }

    val emailChanged = email.trim().lowercase() != initialEmail && email.trim().length > 3
    val emailStateColor = if (emailChanged && !emailVerifiedForNew) VipBhagwa else VipEmerald
    val emailStateText = when {
        emailChanged && !emailVerifiedForNew -> "OTP Required"
        emailVerified || emailVerifiedForNew -> "✓ Verified"
        else -> ""
    }

    val openDatePicker: () -> Unit = {
        val cal = Calendar.getInstance()
        val parts = dateOfBirth.split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                cal.set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
            }
        }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                dateOfBirth = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF4D0B14),
                    border = BorderStroke(1.dp, VipAmberLight.copy(alpha = 0.45f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = data.visuals.message,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = VipAmberLight
                        ),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        },
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFDF5), VipCreamBg, Color(0xFFF7E2AA))
                )
            )
            .testTag("edit_profile_screen_root")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .imePadding()
        ) {
            VipEditHeader(
                username = username,
                identity = identity,
                isMember = isMember,
                planPrice = planPrice,
                onBackClick = onBackClick,
                onUpgradeClick = openUpgradePage
            )

            if (isLoadingPage || isSaving) {
                LinearProgressIndicator(
                    color = VipBhagwa,
                    trackColor = VipBorderGold,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!isMember) {
                        VipMembershipCtaCard(
                            planTitle = planTitle,
                            planPrice = planPrice,
                            planCode = planCode,
                            onUpgradeClick = openUpgradePage
                        )
                    }

                    VipCoverProfileCard(
                        coverUrl = coverUrl,
                        localCoverPath = localCoverPath,
                        profileUrl = profileUrl,
                        localProfilePath = localProfilePath,
                        onPickCover = { launchPicker(EditImageTarget.COVER) },
                        onPickProfile = { launchPicker(EditImageTarget.PROFILE) }
                    )

                    // Main Profile Form Card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = VipCardWhite,
                        border = BorderStroke(1.5.dp, VipBorderGold),
                        shadowElevation = 5.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.edit_profile_basic_section),
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = VipMaroon
                                )
                            )

                            // Name
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                VipFieldLabel(stringResource(R.string.edit_profile_name_label))
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = vipFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("edit_profile_name_field")
                                )
                            }

                            // Username with live availability badge
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    VipFieldLabel(stringResource(R.string.edit_profile_username_label))
                                    Text(
                                        text = usernameBadgeText,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = if (usernameAvailable) VipEmerald else VipDanger
                                        ),
                                        modifier = Modifier.testTag("edit_profile_username_badge")
                                    )
                                }
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = sanitizeUsername(it) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = vipFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("edit_profile_username_field")
                                )
                            }

                            // Phone Numbers
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    VipFieldLabel(stringResource(R.string.edit_profile_contact_label))
                                    OutlinedTextField(
                                        value = contactNumber,
                                        onValueChange = { contactNumber = it },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = vipFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("edit_profile_contact_field")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        VipFieldLabel(stringResource(R.string.edit_profile_mobile_label))
                                        OutlinedTextField(
                                            value = mobileNumber,
                                            onValueChange = { mobileNumber = it },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = vipFieldColors(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("edit_profile_mobile_field")
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        VipFieldLabel(stringResource(R.string.edit_profile_whatsapp_label))
                                        OutlinedTextField(
                                            value = whatsappNumber,
                                            onValueChange = { whatsappNumber = it },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = vipFieldColors(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("edit_profile_whatsapp_field")
                                        )
                                    }
                                }
                            }

                            // Bio (max 250)
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    VipFieldLabel(stringResource(R.string.edit_profile_bio_label))
                                    Text(
                                        text = "${bio.length}/250",
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = VipInkMuted)
                                    )
                                }
                                OutlinedTextField(
                                    value = bio,
                                    onValueChange = { bio = it.take(250) },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = vipFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("edit_profile_bio_field")
                                )
                            }

                            // Email OTP Box
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = VipCreamSoft,
                                border = BorderStroke(1.dp, VipBorderGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VipFieldLabel(stringResource(R.string.edit_profile_email_label))
                                        if (emailStateText.isNotBlank()) {
                                            Text(
                                                text = emailStateText,
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = emailStateColor
                                                )
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = {
                                            email = it
                                            if (it.trim().lowercase() != initialEmail) {
                                                emailVerifiedForNew = false
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = vipFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("edit_profile_email_field")
                                    )
                                    if (emailChanged && !emailVerifiedForNew) {
                                        Button(
                                            onClick = {
                                                isOtpBusy = true
                                                scope.launch {
                                                    val res = repository.sendEmailOtp(email, fullName)
                                                    isOtpBusy = false
                                                    if (res.ok) showOtpBox = true
                                                    showToast(res.message)
                                                }
                                            },
                                            enabled = !isOtpBusy,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color.Transparent,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(VipGradientBrush)
                                                .testTag("edit_profile_send_otp_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.edit_profile_send_otp),
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            )
                                        }
                                    }
                                    AnimatedVisibility(visible = showOtpBox && emailChanged && !emailVerifiedForNew) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.testTag("edit_profile_otp_box")
                                        ) {
                                            OutlinedTextField(
                                                value = otpCode,
                                                onValueChange = { otpCode = it.filter { c -> c.isDigit() }.take(6) },
                                                placeholder = { Text("6-digit OTP") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = vipFieldColors(),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("edit_profile_otp_input")
                                            )
                                            Button(
                                                onClick = {
                                                    isOtpBusy = true
                                                    scope.launch {
                                                        val res = repository.verifyEmailOtp(email, otpCode)
                                                        isOtpBusy = false
                                                        if (res.ok) {
                                                            emailVerifiedForNew = true
                                                            showOtpBox = false
                                                        }
                                                        showToast(res.message)
                                                    }
                                                },
                                                enabled = !isOtpBusy && otpCode.length == 6,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = VipEmerald,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("edit_profile_verify_otp_button")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.edit_profile_verify_otp),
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

                            // Gender
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                VipFieldLabel(stringResource(R.string.edit_profile_gender_label))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("male" to "Male", "female" to "Female", "other" to "Other").forEach { (value, label) ->
                                        FilterChip(
                                            selected = gender == value,
                                            onClick = { gender = value },
                                            label = {
                                                Text(
                                                    text = label,
                                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = VipBhagwa,
                                                selectedLabelColor = Color.White,
                                                containerColor = VipCreamSoft,
                                                labelColor = VipInk
                                            ),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                            }

                            // DOB
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                VipFieldLabel(stringResource(R.string.edit_profile_dob_label))
                                OutlinedTextField(
                                    value = dateOfBirth,
                                    onValueChange = { dateOfBirth = it },
                                    placeholder = { Text("YYYY-MM-DD") },
                                    trailingIcon = {
                                        IconButton(onClick = openDatePicker) {
                                            Icon(
                                                imageVector = Icons.Rounded.CalendarMonth,
                                                contentDescription = stringResource(R.string.edit_profile_pick_dob_cd),
                                                tint = VipBhagwa
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = vipFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("edit_profile_dob_field")
                                )
                            }

                            // District Search -> Auto State & Country
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = VipCreamSoft,
                                border = BorderStroke(1.dp, VipBorderGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VipFieldLabel(stringResource(R.string.edit_profile_district_label))
                                    OutlinedTextField(
                                        value = districtQuery,
                                        onValueChange = { districtQuery = it },
                                        placeholder = { Text(stringResource(R.string.edit_profile_district_hint), fontSize = 12.5.sp) },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = VipInkMuted) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = vipFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("edit_profile_district_field")
                                    )
                                    AnimatedVisibility(visible = showDistrictDropdown, enter = fadeIn(), exit = fadeOut()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, VipBorderGold),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("edit_profile_district_results")
                                        ) {
                                            if (districtResults.isEmpty()) {
                                                Text(
                                                    text = "नहीं मिला",
                                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.sp, color = VipDanger),
                                                    modifier = Modifier.padding(12.dp)
                                                )
                                            } else {
                                                Column {
                                                    districtResults.take(8).forEachIndexed { idx, item ->
                                                        if (idx > 0) HorizontalDivider(color = Color(0xFFF5E6C8))
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .defaultMinSize(minHeight = 48.dp)
                                                                .clickable {
                                                                    suppressDistrictSearch = true
                                                                    selectedDistrict = item.districtEn
                                                                    selectedState = item.stateEn
                                                                    selectedCountry = item.countryEn
                                                                    districtQuery = item.districtEn
                                                                    showDistrictDropdown = false
                                                                }
                                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "${item.districtEn} (${item.stateEn}, ${item.countryEn})",
                                                                style = TextStyle(
                                                                    fontFamily = PoppinsFontFamily,
                                                                    fontWeight = FontWeight.Medium,
                                                                    fontSize = 12.5.sp,
                                                                    color = VipInk
                                                                ),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        LocationSummaryChip("ज़िला", selectedDistrict, Modifier.weight(1f))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        LocationSummaryChip("राज्य", selectedState, Modifier.weight(1f))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        LocationSummaryChip("देश", selectedCountry, Modifier.weight(1f))
                                    }
                                }
                            }

                            // Full Address
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                VipFieldLabel(stringResource(R.string.edit_profile_address_label))
                                OutlinedTextField(
                                    value = fullAddress,
                                    onValueChange = { fullAddress = it },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = vipFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("edit_profile_address_field")
                                )
                            }

                            // Aadhaar Number + Front/Back
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VipFieldLabel(stringResource(R.string.edit_profile_aadhaar_label))
                                OutlinedTextField(
                                    value = aadhaarNumber,
                                    onValueChange = { aadhaarNumber = it.filter { c -> c.isDigit() }.take(12) },
                                    placeholder = { Text(stringResource(R.string.edit_profile_aadhaar_hint)) },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = vipFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("edit_profile_aadhaar_field")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VipAadhaarCardSlot(
                                        label = "Aadhaar Front",
                                        buttonText = stringResource(R.string.edit_profile_upload_front),
                                        remoteUrl = aadhaarFrontUrl,
                                        localPath = localAadFrontPath,
                                        uploadContentDesc = stringResource(R.string.edit_profile_pick_aadhaar_front_cd),
                                        testTag = "edit_profile_aadhaar_front_button",
                                        onUploadClick = { launchPicker(EditImageTarget.AADHAAR_FRONT) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    VipAadhaarCardSlot(
                                        label = "Aadhaar Back",
                                        buttonText = stringResource(R.string.edit_profile_upload_back),
                                        remoteUrl = aadhaarBackUrl,
                                        localPath = localAadBackPath,
                                        uploadContentDesc = stringResource(R.string.edit_profile_pick_aadhaar_back_cd),
                                        testTag = "edit_profile_aadhaar_back_button",
                                        onUploadClick = { launchPicker(EditImageTarget.AADHAAR_BACK) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Save Profile Button
                            Button(
                                onClick = {
                                    val cleanName = fullName.trim()
                                    val cleanUser = sanitizeUsername(username)
                                    if (cleanName.length < 2) {
                                        showToast("नाम आवश्यक है")
                                        return@Button
                                    }
                                    if (cleanUser.length < 3) {
                                        showToast("Username कम से कम 3 अक्षरों का होना चाहिए")
                                        return@Button
                                    }
                                    if (emailChanged && !emailVerifiedForNew) {
                                        showToast("नया Email सेव करने से पहले OTP से verify करें")
                                        return@Button
                                    }
                                    isSaving = true
                                    scope.launch {
                                        val payload = EditProfileSavePayload(
                                            fullName = cleanName,
                                            username = cleanUser,
                                            contactNumber = contactNumber,
                                            mobileNumber = mobileNumber,
                                            whatsappNumber = whatsappNumber,
                                            bio = bio,
                                            email = email,
                                            gender = gender,
                                            dateOfBirth = dateOfBirth,
                                            districtName = selectedDistrict,
                                            stateName = selectedState,
                                            countryName = selectedCountry,
                                            fullAddress = fullAddress,
                                            aadhaarNumber = aadhaarNumber,
                                            profileDataUrl = profileDataUrl,
                                            coverDataUrl = coverDataUrl,
                                            aadhaarFrontDataUrl = aadFrontDataUrl,
                                            aadhaarBackDataUrl = aadBackDataUrl
                                        )
                                        val (res, updated) = repository.saveProfile(payload, profile)
                                        isSaving = false
                                        showToast(res.message)
                                        if (res.sessionExpired) {
                                            onSessionExpired()
                                        } else if (res.ok) {
                                            if (updated != null) {
                                                initialEmail = updated.email.trim().lowercase()
                                                initialUsername = updated.username
                                                emailVerified = true
                                                emailVerifiedForNew = false
                                                onProfileSaved(updated)
                                            }
                                            profileDataUrl = ""
                                            coverDataUrl = ""
                                            aadFrontDataUrl = ""
                                            aadBackDataUrl = ""
                                        }
                                    }
                                },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .shadow(6.dp, RoundedCornerShape(50))
                                    .clip(RoundedCornerShape(50))
                                    .background(VipGradientBrush)
                                    .testTag("edit_profile_save_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.edit_profile_saving_btn),
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.edit_profile_save_btn),
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Change Password Card
                    VipChangePasswordCard(
                        currentPassword = currentPassword,
                        newPassword = newPassword,
                        confirmPassword = confirmPassword,
                        onCurrentPasswordChange = { currentPassword = it },
                        onNewPasswordChange = { newPassword = it },
                        onConfirmPasswordChange = { confirmPassword = it },
                        isUpdating = isUpdatingPass,
                        showForgotNotice = showForgotNotice,
                        onUpdatePassword = {
                            if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
                                showToast("सभी पासवर्ड फ़ील्ड भरें")
                                return@VipChangePasswordCard
                            }
                            if (newPassword.length < 6) {
                                showToast("नया पासवर्ड कम से कम 6 अक्षरों का होना चाहिए")
                                return@VipChangePasswordCard
                            }
                            if (newPassword != confirmPassword) {
                                showToast("नया पासवर्ड और Confirm Password मेल नहीं खाते")
                                return@VipChangePasswordCard
                            }
                            isUpdatingPass = true
                            scope.launch {
                                val res = repository.changePassword(currentPassword, newPassword, confirmPassword)
                                isUpdatingPass = false
                                showToast(res.message)
                                if (res.sessionExpired) {
                                    onSessionExpired()
                                } else if (res.forgot) {
                                    showForgotNotice = true
                                } else if (res.ok) {
                                    showForgotNotice = false
                                    currentPassword = ""
                                    newPassword = ""
                                    confirmPassword = ""
                                }
                            }
                        },
                        onForgotPasswordClick = onForgotPasswordClick
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun LocationSummaryChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.5.sp, color = VipInkMuted)
        )
        Text(
            text = value.ifBlank { "—" },
            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = VipInk),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
