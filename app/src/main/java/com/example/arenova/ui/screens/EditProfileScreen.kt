package com.example.arenova.ui.screens

import android.net.Uri
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.arenova.R
import com.example.arenova.ui.components.ArenovaAvatarPresets
import com.example.arenova.ui.components.ProfileAvatarImage
import com.example.arenova.ui.components.extractAvatarInitials
import com.example.arenova.ui.components.resolveAvatarPreset
import com.example.arenova.ui.theme.ArenovaBorderGray
import com.example.arenova.ui.theme.ArenovaDarkText
import com.example.arenova.ui.theme.ArenovaErrorLightBg
import com.example.arenova.ui.theme.ArenovaErrorRed
import com.example.arenova.ui.theme.ArenovaInputBg
import com.example.arenova.ui.theme.ArenovaScreenBg
import com.example.arenova.ui.theme.ArenovaSubtitleGray
import com.example.arenova.ui.theme.ArenovaTheme

private val RevoraGreenStart = Color(0xFF43A047)
private val RevoraGreenEnd = Color(0xFF2E7D32)
private val RevoraGreenPrimary = Color(0xFF388E3C)

private val RevoraGreenGradient = Brush.horizontalGradient(
    colors = listOf(RevoraGreenStart, RevoraGreenEnd)
)

@Composable
fun EditProfileScreen(
    modifier: Modifier = Modifier,
    userName: String = "Angga Dwi Saputro",
    userEmail: String = "user@email.com",
    userPhotoUrl: String = "",
    selectedPhotoUri: Uri? = null,
    isSaving: Boolean = false,
    isUploadingPhoto: Boolean = false,
    initialShowSuccess: Boolean = false,
    saveSuccessMessage: String? = null,
    saveErrorMessage: String? = null,
    onClearMessages: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onPhotoSelected: (Uri) -> Unit = {},
    onAvatarPresetSelected: (String) -> Unit = {},
    onChangePhotoClick: () -> Unit = {},
    onSaveClick: (name: String, email: String, newPassword: String, currentPassword: String) -> Unit = { _, _, _, _ -> },
    onLogoutClick: () -> Unit = {},
    onTabSelected: (DashboardTab) -> Unit = {}
) {
    var nameState by remember { mutableStateOf(userName) }
    var emailState by remember { mutableStateOf(userEmail) }
    var passwordState by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var currentPasswordState by remember { mutableStateOf("") }
    var isCurrentPasswordVisible by remember { mutableStateOf(false) }
    var showSuccessBanner by remember { mutableStateOf(initialShowSuccess) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showAvatarPickerDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoSelected(uri)
        }
    }

    LaunchedEffect(userName) {
        if (userName.isNotBlank()) {
            nameState = userName
        }
    }

    LaunchedEffect(userEmail) {
        if (userEmail.isNotBlank()) {
            emailState = userEmail
        }
    }

    LaunchedEffect(saveSuccessMessage) {
        if (!saveSuccessMessage.isNullOrBlank()) {
            showSuccessBanner = true
            errorMessage = null
            passwordState = ""
            currentPasswordState = ""
        }
    }

    LaunchedEffect(saveErrorMessage) {
        if (!saveErrorMessage.isNullOrBlank()) {
            errorMessage = saveErrorMessage
            showSuccessBanner = false
        }
    }

    val displayedError = errorMessage ?: saveErrorMessage
    val displayedSuccessText = saveSuccessMessage ?: "Profil berhasil diperbarui"
    val isNameError = displayedError == "Nama tidak boleh kosong" && nameState.isBlank()
    val isEmailError = (displayedError == "Email tidak boleh kosong" && emailState.isBlank()) ||
            (displayedError == "Format email tidak valid" &&
                    !Patterns.EMAIL_ADDRESS.matcher(emailState.trim()).matches())
    val isPasswordError = displayedError == "Sandi minimal 6 karakter" &&
            passwordState.isNotBlank() && passwordState.trim().length < 6
    val isCurrentPasswordError = (displayedError == "Masukkan sandi saat ini untuk mengganti sandi" &&
            currentPasswordState.isBlank()) ||
            displayedError == "Sandi saat ini tidak sesuai"

    val scrollState = rememberScrollState()

    LaunchedEffect(showSuccessBanner, displayedError) {
        if (showSuccessBanner || displayedError != null) {
            scrollState.animateScrollTo(0)
        }
    }

    BackHandler {
        onBackClick()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ArenovaScreenBg)
            .statusBarsPadding()
            .imePadding(),
        containerColor = ArenovaScreenBg,
        bottomBar = {
            ArenovaBottomNavigation(
                selectedTab = DashboardTab.PROFIL,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // ==========================================
            // 1. TOP APP BAR: BACK + EDIT PROFILE & AKSI KANAN
            // ==========================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onBackClick() }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_back),
                        contentDescription = "Kembali",
                        tint = ArenovaDarkText,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Edit Profile",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArenovaDarkText
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onNotificationClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_bell),
                            contentDescription = "Notifikasi",
                            tint = ArenovaDarkText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ==========================================
            // 2. BANNER NOTIFIKASI ERROR VALIDASI
            // ==========================================
            AnimatedVisibility(
                visible = displayedError != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = ArenovaErrorLightBg,
                    border = BorderStroke(1.dp, ArenovaErrorRed.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(ArenovaErrorRed, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "!",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = displayedError.orEmpty(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = ArenovaErrorRed
                            )
                        }

                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Tutup Peringatan",
                            tint = ArenovaErrorRed,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable {
                                    errorMessage = null
                                    onClearMessages()
                                }
                        )
                    }
                }
            }

            // ==========================================
            // 3. BANNER NOTIFIKASI SUKSES
            // ==========================================
            AnimatedVisibility(
                visible = showSuccessBanner && displayedError == null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFDCFCE7),
                    border = BorderStroke(1.dp, Color(0xFF86EFAC))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_check_circle),
                                contentDescription = "Sukses",
                                tint = RevoraGreenPrimary,
                                modifier = Modifier.size(22.dp)
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = displayedSuccessText,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RevoraGreenEnd
                            )
                        }

                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Tutup Notifikasi",
                            tint = RevoraGreenEnd,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable {
                                    showSuccessBanner = false
                                    onClearMessages()
                                }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ==========================================
            // 4. FOTO PROFIL DENGAN BADGE WARNA/AVATAR
            // ==========================================
            val triggerAvatarPicker = {
                if (!isUploadingPhoto) {
                    onChangePhotoClick()
                    showAvatarPickerDialog = true
                }
            }

            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier.size(100.dp)
            ) {
                ProfileAvatarImage(
                    photoUrl = userPhotoUrl,
                    userName = nameState,
                    localUri = selectedPhotoUri,
                    isUploading = isUploadingPhoto,
                    contentDescription = "Foto Profil",
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .border(3.dp, Color.White, CircleShape)
                        .shadow(elevation = 3.dp, shape = CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { triggerAvatarPicker() }
                )

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            brush = RevoraGreenGradient,
                            shape = CircleShape
                        )
                        .border(2.dp, Color.White, CircleShape)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { triggerAvatarPicker() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_camera),
                        contentDescription = "Ubah Foto Profil",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (nameState.isNotBlank()) nameState else "Angga Dwi Saputro",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = ArenovaDarkText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ==========================================
            // 5. KARTU FORM EDIT PROFIL
            // ==========================================
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    // --- 5.1 Nama Lengkap ---
                    Text(
                        text = "Nama Lengkap",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = ArenovaSubtitleGray
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    BasicTextField(
                        value = nameState,
                        onValueChange = {
                            nameState = it
                            if (isNameError && it.isNotBlank()) errorMessage = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(ArenovaInputBg, RoundedCornerShape(12.dp))
                            .border(
                                BorderStroke(1.dp, if (isNameError) ArenovaErrorRed else ArenovaBorderGray),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 16.dp),
                        textStyle = TextStyle(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = ArenovaDarkText
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(RevoraGreenPrimary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (nameState.isEmpty()) {
                                    Text(
                                        text = "Angga Dwi Saputro",
                                        fontSize = 14.5.sp,
                                        color = ArenovaSubtitleGray
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // --- 5.2 Email (Read-only) ---
                    Text(
                        text = "Email (tidak dapat diubah)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = ArenovaSubtitleGray
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    BasicTextField(
                        value = emailState,
                        onValueChange = {},
                        enabled = false,
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp))
                            .border(
                                BorderStroke(1.dp, ArenovaBorderGray),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 16.dp),
                        textStyle = TextStyle(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = ArenovaSubtitleGray
                        ),
                        singleLine = true,
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (emailState.isEmpty()) {
                                    Text(
                                        text = "user@email.com",
                                        fontSize = 14.5.sp,
                                        color = ArenovaSubtitleGray
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // --- 5.3 Edit Sandi ---
                    Text(
                        text = "Edit Sandi",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = ArenovaSubtitleGray
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    ProfilePasswordInput(
                        value = passwordState,
                        onValueChange = {
                            passwordState = it
                            if (it.isBlank()) currentPasswordState = ""
                            if (isPasswordError && (it.isBlank() || it.trim().length >= 6)) {
                                errorMessage = null
                            }
                        },
                        placeholder = "Masukkan sandi baru (opsional)",
                        isPasswordVisible = isPasswordVisible,
                        onToggleVisibility = { isPasswordVisible = !isPasswordVisible },
                        isError = isPasswordError,
                        imeAction = if (passwordState.isNotBlank()) ImeAction.Next else ImeAction.Done
                    )

                    AnimatedVisibility(visible = passwordState.isNotBlank()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Sandi Saat Ini",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = ArenovaSubtitleGray
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            ProfilePasswordInput(
                                value = currentPasswordState,
                                onValueChange = {
                                    currentPasswordState = it
                                    if (isCurrentPasswordError && it.isNotBlank()) {
                                        errorMessage = null
                                    }
                                },
                                placeholder = "Masukkan sandi saat ini",
                                isPasswordVisible = isCurrentPasswordVisible,
                                onToggleVisibility = { isCurrentPasswordVisible = !isCurrentPasswordVisible },
                                isError = isCurrentPasswordError,
                                imeAction = ImeAction.Done
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ==========================================
            // 6. TOMBOL SIMPAN PERUBAHAN
            // ==========================================
            Button(
                onClick = {
                    val trimmedName = nameState.trim()
                    val trimmedEmail = emailState.trim()
                    val trimmedPassword = passwordState.trim()
                    val trimmedCurrentPassword = currentPasswordState.trim()

                    when {
                        trimmedName.isBlank() -> {
                            errorMessage = "Nama tidak boleh kosong"
                            showSuccessBanner = false
                        }
                        trimmedPassword.isNotBlank() && trimmedPassword.length < 6 -> {
                            errorMessage = "Sandi minimal 6 karakter"
                            showSuccessBanner = false
                        }
                        trimmedPassword.isNotBlank() && trimmedCurrentPassword.isBlank() -> {
                            errorMessage = "Masukkan sandi saat ini untuk mengganti sandi"
                            showSuccessBanner = false
                        }
                        else -> {
                            errorMessage = null
                            showSuccessBanner = false
                            onClearMessages()
                            onSaveClick(trimmedName, trimmedEmail, trimmedPassword, trimmedCurrentPassword)
                        }
                    }
                },
                enabled = !isSaving && !isUploadingPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(14.dp),
                        ambientColor = RevoraGreenPrimary.copy(alpha = 0.35f),
                        spotColor = RevoraGreenPrimary.copy(alpha = 0.45f)
                    ),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    disabledContainerColor = Color.Transparent,
                    disabledContentColor = Color.White
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(brush = RevoraGreenGradient),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSaving) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "MENYIMPAN...",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = 0.6.sp
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_save),
                                contentDescription = "Simpan",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SIMPAN PERUBAHAN",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==========================================
            // 7. TOMBOL LOGOUT
            // ==========================================
            Button(
                onClick = onLogoutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenovaErrorLightBg,
                    contentColor = ArenovaErrorRed
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_back),
                        contentDescription = "Keluar",
                        tint = ArenovaErrorRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "LOGOUT",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArenovaErrorRed,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ==========================================
            // 8. FOOTER VERSI APLIKASI
            // ==========================================
            Text(
                text = "Versi 2.4.0 • Arenova Sports Hub",
                fontSize = 12.sp,
                color = ArenovaSubtitleGray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showAvatarPickerDialog) {
        val activePresetKey = resolveAvatarPreset(userPhotoUrl, nameState).key
        val initials = extractAvatarInitials(nameState)
        Dialog(onDismissRequest = { showAvatarPickerDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Pilih Warna Avatar",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArenovaDarkText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Inisial nama Anda ditampilkan otomatis",
                        fontSize = 13.sp,
                        color = ArenovaSubtitleGray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    ArenovaAvatarPresets.chunked(4).forEach { rowPresets ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowPresets.forEach { preset ->
                                val isSelected = preset.key == activePresetKey
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(
                                            brush = Brush.linearGradient(
                                                colors = listOf(preset.startColor, preset.endColor)
                                            )
                                        )
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(3.dp, ArenovaDarkText, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable {
                                            onAvatarPresetSelected(preset.key)
                                            showAvatarPickerDialog = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initials,
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { showAvatarPickerDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF1F5F9),
                            contentColor = ArenovaDarkText
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Tutup", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordEyeIcon(
    isVisible: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = 1.7.dp.toPx()

        val eyePath = Path().apply {
            moveTo(w * 0.08f, h * 0.5f)
            cubicTo(
                w * 0.28f, h * 0.18f,
                w * 0.72f, h * 0.18f,
                w * 0.92f, h * 0.5f
            )
            cubicTo(
                w * 0.72f, h * 0.82f,
                w * 0.28f, h * 0.82f,
                w * 0.08f, h * 0.5f
            )
            close()
        }

        drawPath(
            path = eyePath,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        drawCircle(
            color = tint,
            radius = w * 0.14f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = strokeWidth)
        )

        if (!isVisible) {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.84f),
                end = Offset(w * 0.84f, h * 0.16f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ProfilePasswordInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPasswordVisible: Boolean,
    onToggleVisibility: () -> Unit,
    isError: Boolean,
    imeAction: ImeAction
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(ArenovaInputBg, RoundedCornerShape(12.dp))
            .border(
                BorderStroke(1.dp, if (isError) ArenovaErrorRed else ArenovaBorderGray),
                RoundedCornerShape(12.dp)
            )
            .padding(start = 16.dp, end = 12.dp),
        textStyle = TextStyle(
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            color = ArenovaDarkText
        ),
        singleLine = true,
        visualTransformation = if (isPasswordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        cursorBrush = SolidColor(RevoraGreenPrimary),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction
        ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 14.5.sp,
                            color = ArenovaSubtitleGray
                        )
                    }
                    innerTextField()
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onToggleVisibility() },
                    contentAlignment = Alignment.Center
                ) {
                    PasswordEyeIcon(
                        isVisible = isPasswordVisible,
                        tint = ArenovaSubtitleGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun EditProfileScreenPreview() {
    ArenovaTheme {
        EditProfileScreen(
            userName = "Angga Dwi Saputro",
            userEmail = "user@email.com",
            initialShowSuccess = false
        )
    }
}