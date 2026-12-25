package com.example.ui.registration

import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.GenderOption
import com.example.data.LocationOption
import com.example.data.PortalUrls
import com.example.data.RegistrationDefaults
import com.example.data.SanatanamNetworkClient
import com.example.data.UsernameAvailability
import com.example.data.WebpUploadAsset
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.RegistrationImageHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Exact Light Sunburst Cream-Gold-Saffron Palette
val RegBgCream = Color(0xFFFDF4D7)
val RegCardCream = Color(0xFFFFFDF5)
val RegBorderGold = Color(0xFFE7CE92)
val RegOrange = Color(0xFFFF8C00)
val RegVermilion = Color(0xFFD9480F)
val RegBrownInk = Color(0xFF6B2D0B)
val RegMutedInk = Color(0xFF8A542B)
val RegSuccessGreen = Color(0xFF15803D)
val RegErrorRed = Color(0xFFB91C1C)

@Composable
fun RegistrationBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFDF5), RegBgCream, Color(0xFFFBE9BA))
                )
            )
    ) {
        content()
    }
}

@Composable
fun RegistrationTopBar(
    totalSteps: Int,
    currentStep: Int,
    language: AppLanguage,
    onBackClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            onClick = onBackClick,
            shape = CircleShape,
            color = RegCardCream,
            border = BorderStroke(1.2.dp, RegBorderGold),
            shadowElevation = 2.dp,
            modifier = Modifier
                .size(48.dp)
                .testTag("reg_back_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = RegVermilion,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (totalSteps > 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (totalSteps > 7) 5.dp else 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                for (step in 1..totalSteps) {
                    val isCurrent = step == currentStep
                    val isDone = step < currentStep
                    Box(
                        modifier = Modifier
                            .height(if (isCurrent) 9.dp else 7.dp)
                            .width(if (isCurrent) 22.dp else 7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                when {
                                    isCurrent -> RegVermilion
                                    isDone -> RegOrange
                                    else -> RegBorderGold
                                }
                            )
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            onClick = onToggleLanguage,
            shape = RoundedCornerShape(50),
            color = RegCardCream,
            border = BorderStroke(1.2.dp, RegBorderGold),
            shadowElevation = 2.dp,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("reg_language_toggle")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (language == AppLanguage.HI) "हिंदी / EN" else "EN / हिंदी",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = RegBrownInk
                    )
                )
            }
        }
    }
}

@Composable
fun RegistrationHeaderBrand(
    subtitle: String,
    stepText: String? = null
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .shadow(5.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(RegOrange, RegVermilion)))
                .padding(2.5.dp)
                .clip(CircleShape)
                .background(Color.White)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(PortalUrls.OFFICIAL_LOGO)
                    .crossfade(false)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(context),
                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                contentDescription = stringResource(R.string.cd_sanatanam_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "SHRI SANATANAM",
            style = TextStyle(
                fontFamily = CinzelDecorativeFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                letterSpacing = 1.4.sp,
                color = RegVermilion
            ),
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontSize = 16.sp,
                color = RegBrownInk
            ),
            textAlign = TextAlign.Center
        )
        if (!stepText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(RegOrange.copy(alpha = 0.14f))
                    .border(1.dp, RegOrange.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 3.dp)
            ) {
                Text(
                    text = stepText,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = RegVermilion
                    )
                )
            }
        }
    }
}

@Composable
fun RegFormCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RegCardCream,
        shadowElevation = 6.dp,
        border = BorderStroke(1.3.dp, RegBorderGold),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@Composable
fun RegStepTitle(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontSize = 20.sp,
                color = RegBrownInk
            )
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = RegMutedInk
                )
            )
        }
    }
}

@Composable
fun RegAlertBanner(message: String, isError: Boolean) {
    val bg = if (isError) Color(0xFFFEE2E2) else Color(0xFFDCFCE7)
    val fg = if (isError) RegErrorRed else RegSuccessGreen
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = fg
                )
            )
        }
    }
}

@Composable
fun RegTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    isPassword: Boolean = false,
    enabled: Boolean = true,
    testTag: String = ""
) {
    var passwordVisible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        label = {
            Text(
                text = label,
                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.sp)
            )
        },
        placeholder = {
            if (placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 13.sp,
                        color = RegMutedInk.copy(alpha = 0.55f)
                    )
                )
            }
        },
        trailingIcon = if (isPassword) {
            {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = RegVermilion
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RegOrange,
            unfocusedBorderColor = RegBorderGold,
            focusedLabelColor = RegVermilion,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedTextColor = RegBrownInk,
            unfocusedTextColor = RegBrownInk,
            cursorColor = RegVermilion
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    )
}

@Composable
fun UsernameCheckerField(
    username: String,
    availability: UsernameAvailability,
    isHindi: Boolean,
    onUsernameChange: (String) -> Unit,
    testTag: String = "reg_username_input"
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RegTextField(
            value = username,
            onValueChange = onUsernameChange,
            label = if (isHindi) "यूज़रनेम (Username) *" else "Username *",
            placeholder = "e.g. sanatan_bhakt",
            keyboardType = KeyboardType.Ascii,
            testTag = testTag
        )

        val previewHandle = username.ifBlank { "username" }
        Text(
            text = "shrisanatanam.com/$previewHandle",
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
                color = RegMutedInk
            )
        )

        val (statusText, statusColor) = when (availability) {
            UsernameAvailability.IDLE -> "" to RegMutedInk
            UsernameAvailability.TOO_SHORT -> (if (isHindi) "कम से कम 3 अक्षर (a-z, 0-9, _)" else "Minimum 3 characters (a-z, 0-9, _)") to RegErrorRed
            UsernameAvailability.INVALID_CHARS -> (if (isHindi) "केवल a-z, 0-9 और _ मान्य हैं" else "Only a-z, 0-9 and _ allowed") to RegErrorRed
            UsernameAvailability.CHECKING -> (if (isHindi) "उपलब्धता जाँची जा रही है..." else "Checking availability...") to RegOrange
            UsernameAvailability.AVAILABLE -> (if (isHindi) "✓ यूज़रनेम उपलब्ध है!" else "✓ Username is available!") to RegSuccessGreen
            UsernameAvailability.TAKEN -> (if (isHindi) "✕ यह यूज़रनेम पहले से लिया जा चुका है" else "✕ Username already taken") to RegErrorRed
            UsernameAvailability.ERROR -> (if (isHindi) "नियम मान्य (सर्वर जाँच सबमिट पर)" else "Valid format (verified on submit)") to RegMutedInk
        }

        if (statusText.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (availability == UsernameAvailability.CHECKING) {
                    CircularProgressIndicator(
                        color = RegOrange,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = statusText,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = statusColor
                    )
                )
            }
        }
    }
}

@Composable
fun GenderSelectorRow(
    selected: GenderOption?,
    isHindi: Boolean,
    onSelect: (GenderOption) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (isHindi) "लिंग (Gender) *" else "Gender *",
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = RegBrownInk
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GenderOption.entries.forEach { option ->
                val isSelected = selected == option
                Surface(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) RegVermilion else Color.White,
                    border = BorderStroke(1.2.dp, if (isSelected) RegVermilion else RegBorderGold),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("gender_${option.apiValue}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = if (isHindi) option.labelHi else option.labelEn,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = if (isSelected) Color.White else RegBrownInk
                            )
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DobPickerField(
    dob: String,
    isHindi: Boolean,
    onDobSelected: (String) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    Surface(
        onClick = { showPicker = true },
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.2.dp, RegBorderGold),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .testTag("reg_dob_picker")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (isHindi) "जन्म तिथि (Date of Birth) *" else "Date of Birth *",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 11.5.sp,
                        color = RegMutedInk
                    )
                )
                Text(
                    text = dob.ifBlank { if (isHindi) "तारीख चुनें (YYYY-MM-DD)" else "Select date (YYYY-MM-DD)" },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = if (dob.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 14.sp,
                        color = if (dob.isNotBlank()) RegBrownInk else RegMutedInk.copy(alpha = 0.6f)
                    )
                )
            }
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = RegVermilion
            )
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = 946684800000L) // 2000-01-01 default
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ms = state.selectedDateMillis
                        if (ms != null) {
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                            onDobSelected(fmt.format(Date(ms)))
                        }
                        showPicker = false
                    }
                ) {
                    Text(if (isHindi) "चुनें" else "OK", color = RegVermilion, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(if (isHindi) "रद्द करें" else "Cancel", color = RegMutedInk)
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
fun WebpPhotoUploadCard(
    title: String,
    subtitle: String,
    asset: WebpUploadAsset?,
    previewAspect: Float,
    outputWidth: Int,
    outputHeight: Int,
    filePrefix: String,
    isHindi: Boolean,
    onCropped: (WebpUploadAsset) -> Unit,
    testTagPrefix: String
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var activeCropPath by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraPath by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var isPreparingPhoto by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isPreparingPhoto = true
            scope.launch {
                val safeFile = RegistrationImageHelper.copyUriToSafeFile(context, uri, filePrefix)
                isPreparingPhoto = false
                if (safeFile != null) {
                    activeCropPath = safeFile.absolutePath
                } else {
                    Toast.makeText(
                        context,
                        if (isHindi) "फ़ोटो लोड नहीं हो सकी। कृपया फिर चुनें।" else "Could not load photo. Please pick again.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraPath
        if (success && !path.isNullOrBlank() && File(path).exists() && File(path).length() > 0L) {
            activeCropPath = path
        } else if (!success && !path.isNullOrBlank()) {
            // Clean up empty file only on cancel
            runCatching {
                val f = File(path)
                if (f.exists() && f.length() == 0L) f.delete()
            }
        }
        pendingCameraPath = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val (uri, file) = RegistrationImageHelper.createCameraOutputUri(context, filePrefix)
                pendingCameraPath = file.absolutePath
                cameraLauncher.launch(uri)
            }.onFailure {
                pendingCameraPath = null
                Toast.makeText(context, if (isHindi) "कैमरा खोलने में असमर्थ" else "Unable to open camera", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, if (isHindi) "कैमरा अनुमति आवश्यक है। कृपया फ़ाइल्स/गैलरी का उपयोग करें।" else "Camera permission denied. Please use Files/Gallery.", Toast.LENGTH_LONG).show()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.2.dp, if (asset != null) RegSuccessGreen.copy(alpha = 0.6f) else RegBorderGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = RegBrownInk
                        )
                    )
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.sp,
                            color = RegMutedInk
                        )
                    )
                }
                if (asset != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFDCFCE7))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "WebP • ${asset.sizeKbText}",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                color = RegSuccessGreen
                            )
                        )
                    }
                }
            }

            if (isPreparingPhoto) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(
                        color = RegOrange,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isHindi) "फ़ोटो तैयार की जा रही है..." else "Preparing photo...",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.sp, color = RegMutedInk)
                    )
                }
            }

            if (asset != null) {
                val previewBitmap = remember(asset.filePath) {
                    RegistrationImageHelper.decodeFilePreviewSafe(asset.filePath, maxDim = 720)
                }
                if (previewBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFDF4D7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(previewAspect)
                        )
                    }
                    if (asset.sourceUri.isNotBlank()) {
                        val safeSourcePath = remember(asset.sourceUri) {
                            val parsed = runCatching { Uri.parse(asset.sourceUri) }.getOrNull()
                            if (parsed?.scheme == "file") parsed.path else null
                        }
                        if (!safeSourcePath.isNullOrBlank() && File(safeSourcePath).exists()) {
                            TextButton(
                                onClick = { activeCropPath = safeSourcePath },
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .testTag("${testTagPrefix}_recrop_btn")
                            ) {
                                Text(
                                    text = if (isHindi) "✂️ पुनः क्रॉप करें" else "✂️ Re-Crop Photo",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = RegVermilion
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val permCheck = ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA)
                        if (permCheck == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            runCatching {
                                val (uri, file) = RegistrationImageHelper.createCameraOutputUri(context, filePrefix)
                                pendingCameraPath = file.absolutePath
                                cameraLauncher.launch(uri)
                            }.onFailure {
                                pendingCameraPath = null
                                Toast.makeText(context, if (isHindi) "कैमरा खोलने में असमर्थ" else "Unable to open camera", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RegOrange),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_camera_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = RegVermilion,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isHindi) "कैमरा" else "Camera",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = RegBrownInk
                        )
                    )
                }

                Button(
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RegOrange),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_files_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isHindi) "फ़ाइल्स" else "Files",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = Color.White
                        )
                    )
                }
            }
        }
    }

    activeCropPath?.let { path ->
        val safeUri = remember(path) { Uri.fromFile(File(path)) }
        ImageCropperDialog(
            spec = CropRequestSpec(
                sourceUri = safeUri,
                title = title,
                aspectRatio = previewAspect,
                outputWidth = outputWidth,
                outputHeight = outputHeight,
                filePrefix = filePrefix
            ),
            isHindi = isHindi,
            onDismiss = { activeCropPath = null },
            onCropped = { croppedAsset ->
                activeCropPath = null
                onCropped(croppedAsset)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BioEditorWithTemplates(
    bio: String,
    isHindi: Boolean,
    onBioChange: (String) -> Unit
) {
    val templates = if (isHindi) RegistrationDefaults.bioTemplatesHi else RegistrationDefaults.bioTemplatesEn
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RegTextField(
            value = bio,
            onValueChange = { if (it.length <= 160) onBioChange(it) },
            label = if (isHindi) "परिचय / Bio * (अधिकतम 160 अक्षर)" else "Bio * (Max 160 chars)",
            placeholder = if (isHindi) "अपने बारे में संक्षेप में लिखें..." else "Write briefly about yourself...",
            singleLine = false,
            maxLines = 4,
            testTag = "reg_bio_input"
        )
        Text(
            text = "${bio.length} / 160",
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = RegMutedInk
            ),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End
        )
        Text(
            text = if (isHindi) "त्वरित बायो टेम्पलेट (क्लिक करते ही भर जाएगा):" else "Quick Bio Templates (Tap to fill):",
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = RegBrownInk
            )
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            templates.forEachIndexed { idx, tpl ->
                Surface(
                    onClick = { onBioChange(tpl.take(160)) },
                    shape = RoundedCornerShape(12.dp),
                    color = RegBgCream,
                    border = BorderStroke(1.dp, RegBorderGold),
                    modifier = Modifier.testTag("bio_tpl_$idx")
                ) {
                    Text(
                        text = tpl,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.5.sp,
                            color = RegBrownInk
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RegStepFooterButtons(
    isFirstStep: Boolean,
    isLastStep: Boolean,
    isSubmitting: Boolean,
    isHindi: Boolean,
    onPrevClick: () -> Unit,
    onNextOrSubmitClick: () -> Unit,
    skipLabel: String? = null,
    onSkipClick: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isFirstStep) {
                OutlinedButton(
                    onClick = onPrevClick,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, RegBorderGold),
                    modifier = Modifier
                        .weight(0.9f)
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("reg_prev_btn")
                ) {
                    Text(
                        text = if (isHindi) "पीछे" else "Previous",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = RegBrownInk
                        )
                    )
                }
            }

            Button(
                onClick = onNextOrSubmitClick,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1.4f)
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(RegVermilion, RegOrange)))
                    .testTag("reg_next_submit_btn")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                val btnLabel = when {
                    isSubmitting -> if (isHindi) "प्रक्रिया जारी है..." else "Submitting..."
                    isLastStep -> if (isHindi) "पंजीकरण पूर्ण करें" else "Complete Registration"
                    else -> if (isHindi) "आगे बढ़ें →" else "Next →"
                }
                Text(
                    text = btnLabel,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    )
                )
            }
        }

        if (!skipLabel.isNullOrBlank() && onSkipClick != null) {
            TextButton(
                onClick = onSkipClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .testTag("reg_skip_btn")
            ) {
                Text(
                    text = skipLabel,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = RegVermilion
                    )
                )
            }
        }
    }
}

@Composable
fun LocationSearchDialog(
    title: String,
    query: String,
    items: List<LocationOption>,
    isLoading: Boolean,
    isHindi: Boolean,
    onQueryChange: (String) -> Unit,
    onSelect: (LocationOption) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RegCardCream,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = RegBrownInk
                    )
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close", tint = RegMutedInk)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(if (isHindi) "खोजने के लिए टाइप करें..." else "Type to search...")
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null, tint = RegOrange)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = RegOrange)
                    }
                } else if (items.isEmpty()) {
                    Text(
                        text = if (isHindi) "कोई परिणाम नहीं मिला — या नीचे कस्टम नाम से आगे बढ़ें।" else "No matching items found.",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, color = RegMutedInk)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(items) { item ->
                            Surface(
                                onClick = { onSelect(item) },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, RegBorderGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Text(
                                        text = item.name,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            color = RegBrownInk
                                        )
                                    )
                                    if (item.subLabel.isNotBlank()) {
                                        Text(
                                            text = item.subLabel,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 11.sp,
                                                color = RegMutedInk
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isHindi) "बंद करें" else "Close", color = RegVermilion)
            }
        }
    )
}
