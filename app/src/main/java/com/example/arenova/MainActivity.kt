package com.example.arenova

import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.example.arenova.data.model.BookingHistoryItem
import com.example.arenova.data.model.BookingStatus
import com.example.arenova.data.model.QrisGenerator
import com.example.arenova.data.model.QrisTransaction
import com.example.arenova.data.model.UserModel
import com.example.arenova.data.repository.BookingRepository
import com.example.arenova.data.repository.CourtRepository
import com.example.arenova.data.repository.UserRepository
import com.example.arenova.ui.screens.ArenovaSplashScreen
import com.example.arenova.ui.screens.BadmintonListScreen
import com.example.arenova.ui.screens.BookingHistoryScreen
import com.example.arenova.ui.screens.CourtDetailItem
import com.example.arenova.ui.screens.CourtDetailScreen
import com.example.arenova.ui.screens.DashboardScreen
import com.example.arenova.ui.screens.DashboardTab
import com.example.arenova.ui.screens.EditProfileScreen
import com.example.arenova.ui.screens.ForgotPasswordScreen
import com.example.arenova.ui.screens.FutsalListScreen
import com.example.arenova.ui.screens.HelpScreen
import com.example.arenova.ui.screens.LoginScreen
import com.example.arenova.ui.screens.MiniSoccerListScreen
import com.example.arenova.ui.screens.NotificationScreen
import com.example.arenova.ui.screens.OtpVerificationScreen
import com.example.arenova.ui.screens.PadelListScreen
import com.example.arenova.ui.screens.PasswordChangedSuccessScreen
import com.example.arenova.ui.screens.PaymentMethodScreen
import com.example.arenova.ui.screens.PaymentMethodType
import com.example.arenova.ui.screens.PrivacyPolicyScreen
import com.example.arenova.ui.screens.ProfileScreen
import com.example.arenova.ui.screens.RegisterScreen
import com.example.arenova.ui.screens.RegisterSuccessScreen
import com.example.arenova.ui.screens.ResetPasswordScreen
import com.example.arenova.ui.screens.ScanQrisScreen
import com.example.arenova.ui.screens.ScheduleSelectionScreen
import com.example.arenova.ui.screens.SettingsScreen
import com.example.arenova.ui.screens.TermsAndConditionsScreen
import com.example.arenova.ui.screens.buildUserNotifications
import com.example.arenova.ui.theme.ArenovaTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore

enum class ArenovaScreen {
    SPLASH,
    LOGIN,
    REGISTER,
    REGISTER_SUCCESS,
    FORGOT_PASSWORD,
    OTP_VERIFICATION,
    RESET_PASSWORD,
    PASSWORD_CHANGED_SUCCESS,
    DASHBOARD,
    BADMINTON_LIST,
    FUTSAL_LIST,
    MINI_SOCCER_LIST,
    PADEL_LIST,
    COURT_DETAIL,
    SCHEDULE_SELECTION,
    PAYMENT_METHOD,
    SCAN_QRIS,
    BOOKING_HISTORY,
    NOTIFICATIONS,
    PROFILE,
    EDIT_PROFILE,
    SETTINGS,
    HELP,
    TERMS_AND_CONDITIONS,
    PRIVACY_POLICY
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArenovaTheme {
                val context = LocalContext.current
                var currentScreen by remember { mutableStateOf(ArenovaScreen.SPLASH) }
                var previousScreen by remember { mutableStateOf(ArenovaScreen.DASHBOARD) }
                var selectedCourtDetail by remember { mutableStateOf(CourtDetailItem()) }
                var bookingDate by remember { mutableStateOf("01 Jan 2026") }
                var bookingTimeSlot by remember { mutableStateOf("15:00 - 16:00") }
                var bookingTotalPrice by remember { mutableStateOf("Rp 100.000") }
                var pendingQrisTransaction by remember { mutableStateOf<QrisTransaction?>(null) }
                var bookingHistoryList by remember { mutableStateOf<List<BookingHistoryItem>>(emptyList()) }
                var isLoadingBookings by remember { mutableStateOf(false) }
                var readNotificationIds by remember { mutableStateOf<Set<String>>(emptySet()) }
                var currentUserName by remember { mutableStateOf("Angga Dwi Saputro") }
                var currentUserEmail by remember { mutableStateOf("") }
                var currentUserPhotoUrl by remember { mutableStateOf("") }
                var isBookingReminderEnabled by remember { mutableStateOf(true) }
                var isPromoInfoEnabled by remember { mutableStateOf(false) }
                var selectedProfilePhotoUri by remember { mutableStateOf<Uri?>(null) }
                var isUploadingProfilePhoto by remember { mutableStateOf(false) }
                var isSavingProfile by remember { mutableStateOf(false) }
                var editProfileSuccessMsg by remember { mutableStateOf<String?>(null) }
                var editProfileErrorMsg by remember { mutableStateOf<String?>(null) }
                var registeredEmail by remember { mutableStateOf("") }
                var registeredPassword by remember { mutableStateOf("") }
                var resetEmailTarget by remember { mutableStateOf("user@email.com") }
                var isLoginFailed by remember { mutableStateOf(false) }
                var isLoginLoading by remember { mutableStateOf(false) }
                var loginErrorMessage by remember { mutableStateOf("Email atau password salah") }
                var isRegisterFailed by remember { mutableStateOf(false) }
                var isRegisterLoading by remember { mutableStateOf(false) }
                var registerErrorMessage by remember { mutableStateOf("Gagal melakukan registrasi") }
                var badmintonCourts by remember { mutableStateOf<List<CourtDetailItem>>(emptyList()) }
                var futsalCourts by remember { mutableStateOf<List<CourtDetailItem>>(emptyList()) }
                var miniSoccerCourts by remember { mutableStateOf<List<CourtDetailItem>>(emptyList()) }
                var padelCourts by remember { mutableStateOf<List<CourtDetailItem>>(emptyList()) }

                LaunchedEffect(Unit) {
                    CourtRepository.seedInitialDataIfNeeded {
                        CourtRepository.fetchCourtsBySport("Badminton") { badmintonCourts = it }
                        CourtRepository.fetchCourtsBySport("Futsal") { futsalCourts = it }
                        CourtRepository.fetchCourtsBySport("Mini Soccer") { miniSoccerCourts = it }
                        CourtRepository.fetchCourtsBySport("Padel") { padelCourts = it }
                    }
                }

                fun currentUid(): String = try {
                    FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                } catch (_: Exception) {
                    ""
                }

                fun createBookingItem(
                    docId: String,
                    bookingCode: String,
                    status: BookingStatus,
                    paymentMethodTitle: String
                ): BookingHistoryItem {
                    val formattedSlot = bookingTimeSlot
                        .replace("WIB", "")
                        .replace(":", ".")
                        .replace(" - ", "–")
                        .trim()
                    return BookingHistoryItem(
                        id = docId,
                        userId = currentUid(),
                        bookingCode = bookingCode,
                        courtName = selectedCourtDetail.name.ifBlank { "Lapangan A" },
                        sportType = selectedCourtDetail.sportType.ifBlank { "Badminton" },
                        date = bookingDate,
                        timeSlot = formattedSlot,
                        status = status,
                        totalPrice = bookingTotalPrice,
                        paymentMethod = paymentMethodTitle
                    )
                }

                fun openNotificationsFrom(fromScreen: ArenovaScreen) {
                    previousScreen = fromScreen
                    currentScreen = ArenovaScreen.NOTIFICATIONS
                }

                fun navigateByDashboardTab(tab: DashboardTab) {
                    currentScreen = when (tab) {
                        DashboardTab.BERANDA -> ArenovaScreen.DASHBOARD
                        DashboardTab.RIWAYAT -> ArenovaScreen.BOOKING_HISTORY
                        DashboardTab.PROFIL -> ArenovaScreen.PROFILE
                    }
                }

                fun logoutToLogin() {
                    try {
                        FirebaseAuth.getInstance().signOut()
                    } catch (_: Exception) {
                    }
                    currentUserName = "Angga Dwi Saputro"
                    currentUserEmail = ""
                    currentUserPhotoUrl = ""
                    registeredEmail = ""
                    registeredPassword = ""
                    isBookingReminderEnabled = true
                    isPromoInfoEnabled = false
                    selectedProfilePhotoUri = null
                    isUploadingProfilePhoto = false
                    isSavingProfile = false
                    editProfileSuccessMsg = null
                    editProfileErrorMsg = null
                    pendingQrisTransaction = null
                    bookingHistoryList = emptyList()
                    isLoadingBookings = false
                    readNotificationIds = emptySet()
                    isLoginFailed = false
                    isLoginLoading = false
                    currentScreen = ArenovaScreen.LOGIN
                    Toast.makeText(
                        context,
                        "Berhasil keluar dari akun",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                fun refreshUserBookingsFromFirestore(uid: String) {
                    if (uid.isBlank()) {
                        bookingHistoryList = emptyList()
                        isLoadingBookings = false
                        return
                    }
                    isLoadingBookings = true
                    BookingRepository.fetchUserBookings(uid) { remoteBookings ->
                        isLoadingBookings = false
                        if (remoteBookings != null) {
                            bookingHistoryList = remoteBookings
                        }
                    }
                }

                fun syncUserProfileFromFirestore(uid: String) {
                    if (uid.isBlank()) return
                    val authEmail = try {
                        FirebaseAuth.getInstance().currentUser?.email.orEmpty()
                    } catch (_: Exception) {
                        ""
                    }
                    UserRepository.fetchUserProfile(uid) { userModel ->
                        if (userModel != null) {
                            if (userModel.fullName.isNotBlank()) {
                                currentUserName = userModel.fullName
                            }
                            if (authEmail.isNotBlank()) {
                                currentUserEmail = authEmail
                            } else if (userModel.email.isNotBlank()) {
                                currentUserEmail = userModel.email
                            }
                            if (userModel.photoUrl.isNotBlank()) {
                                currentUserPhotoUrl = userModel.photoUrl
                            }
                            isBookingReminderEnabled = userModel.isBookingReminderEnabled
                            isPromoInfoEnabled = userModel.isPromoInfoEnabled
                        }
                    }
                    refreshUserBookingsFromFirestore(uid)
                }

                val handleSystemBack = currentScreen !in setOf(
                    ArenovaScreen.SPLASH,
                    ArenovaScreen.LOGIN,
                    ArenovaScreen.DASHBOARD,
                    ArenovaScreen.SCAN_QRIS,
                    ArenovaScreen.EDIT_PROFILE,
                    ArenovaScreen.NOTIFICATIONS
                )

                BackHandler(enabled = handleSystemBack) {
                    when (currentScreen) {
                        ArenovaScreen.REGISTER -> {
                            isRegisterFailed = false
                            currentScreen = ArenovaScreen.LOGIN
                        }
                        ArenovaScreen.REGISTER_SUCCESS -> {
                            currentScreen = ArenovaScreen.DASHBOARD
                        }
                        ArenovaScreen.FORGOT_PASSWORD,
                        ArenovaScreen.PASSWORD_CHANGED_SUCCESS -> {
                            currentScreen = ArenovaScreen.LOGIN
                        }
                        ArenovaScreen.OTP_VERIFICATION -> {
                            currentScreen = ArenovaScreen.FORGOT_PASSWORD
                        }
                        ArenovaScreen.RESET_PASSWORD -> {
                            currentScreen = ArenovaScreen.OTP_VERIFICATION
                        }
                        ArenovaScreen.BADMINTON_LIST,
                        ArenovaScreen.FUTSAL_LIST,
                        ArenovaScreen.MINI_SOCCER_LIST,
                        ArenovaScreen.PADEL_LIST,
                        ArenovaScreen.BOOKING_HISTORY,
                        ArenovaScreen.PROFILE -> {
                            currentScreen = ArenovaScreen.DASHBOARD
                        }
                        ArenovaScreen.COURT_DETAIL,
                        ArenovaScreen.HELP,
                        ArenovaScreen.TERMS_AND_CONDITIONS,
                        ArenovaScreen.PRIVACY_POLICY -> {
                            currentScreen = previousScreen
                        }
                        ArenovaScreen.SCHEDULE_SELECTION -> {
                            currentScreen = ArenovaScreen.COURT_DETAIL
                        }
                        ArenovaScreen.PAYMENT_METHOD -> {
                            currentScreen = ArenovaScreen.SCHEDULE_SELECTION
                        }
                        ArenovaScreen.SETTINGS -> {
                            currentScreen = ArenovaScreen.PROFILE
                        }
                        else -> Unit
                    }
                }

                Crossfade(
                    targetState = currentScreen,
                    animationSpec = tween(durationMillis = 400),
                    label = "AppScreenTransition"
                ) { screen ->
                    when (screen) {
                        ArenovaScreen.SPLASH -> {
                            ArenovaSplashScreen(
                                onNavigateNext = {
                                    val existingUser = try {
                                        FirebaseAuth.getInstance().currentUser
                                    } catch (_: Exception) {
                                        null
                                    }
                                    if (existingUser != null) {
                                        val email = existingUser.email.orEmpty()
                                        val fallbackName = email.substringBefore("@")
                                            .replace(".", " ")
                                            .split(" ")
                                            .filter { it.isNotBlank() }
                                            .joinToString(" ") { word ->
                                                word.replaceFirstChar { ch -> ch.uppercase() }
                                            }
                                            .ifBlank { "Pengguna Arenova" }
                                        currentUserName = existingUser.displayName?.takeIf { it.isNotBlank() } ?: fallbackName
                                        currentUserEmail = email
                                        currentUserPhotoUrl = existingUser.photoUrl?.toString().orEmpty()
                                        syncUserProfileFromFirestore(existingUser.uid)
                                        currentScreen = ArenovaScreen.DASHBOARD
                                    } else {
                                        currentScreen = ArenovaScreen.LOGIN
                                    }
                                }
                            )
                        }

                        ArenovaScreen.LOGIN -> {
                            LoginScreen(
                                isError = isLoginFailed,
                                errorMessage = loginErrorMessage,
                                isLoading = isLoginLoading,
                                onDismissError = { isLoginFailed = false },
                                onLoginClick = { email, pass ->
                                    val trimmedEmail = email.trim()
                                    val trimmedPass = pass.trim()

                                    if (trimmedEmail.isBlank() || trimmedPass.isBlank()) {
                                        isLoginFailed = true
                                        loginErrorMessage = "Email dan kata sandi tidak boleh kosong"
                                        return@LoginScreen
                                    }

                                    if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                                        isLoginFailed = true
                                        loginErrorMessage = "Format email tidak valid. Gunakan format seperti nama@email.com"
                                        return@LoginScreen
                                    }

                                    isLoginLoading = true
                                    isLoginFailed = false

                                    try {
                                        val auth = FirebaseAuth.getInstance()
                                        auth.signInWithEmailAndPassword(trimmedEmail, trimmedPass)
                                            .addOnCompleteListener { task ->
                                                isLoginLoading = false
                                                if (task.isSuccessful) {
                                                    isLoginFailed = false
                                                    val firebaseUser = auth.currentUser
                                                    val displayName = firebaseUser?.displayName
                                                    val uid = firebaseUser?.uid
                                                    val fallbackName = trimmedEmail.substringBefore("@")
                                                        .replace(".", " ")
                                                        .split(" ")
                                                        .joinToString(" ") { word -> word.replaceFirstChar { char -> char.uppercase() } }

                                                    currentUserName = if (!displayName.isNullOrBlank()) displayName else fallbackName
                                                    currentUserEmail = firebaseUser?.email ?: trimmedEmail
                                                    currentUserPhotoUrl = firebaseUser?.photoUrl?.toString().orEmpty()
                                                    isBookingReminderEnabled = true
                                                    isPromoInfoEnabled = false

                                                    if (uid != null) {
                                                        syncUserProfileFromFirestore(uid)
                                                    }

                                                    Toast.makeText(
                                                        context,
                                                        "Berhasil masuk! Selamat datang, $currentUserName",
                                                        Toast.LENGTH_SHORT
                                                    ).show()

                                                    currentScreen = ArenovaScreen.DASHBOARD
                                                } else {
                                                    isLoginFailed = true
                                                    val rawMsg = task.exception?.localizedMessage ?: ""
                                                    loginErrorMessage = when {
                                                        rawMsg.contains("badly formatted", ignoreCase = true) ->
                                                            "Format email tidak valid. Gunakan format seperti nama@email.com"
                                                        rawMsg.contains("no user record", ignoreCase = true) ||
                                                                rawMsg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ||
                                                                rawMsg.contains("password is invalid", ignoreCase = true) ->
                                                            "Email atau password salah / belum terdaftar"
                                                        rawMsg.contains("network", ignoreCase = true) ->
                                                            "Gagal terhubung: Periksa koneksi internet Anda"
                                                        else -> "Email atau password salah"
                                                    }
                                                }
                                            }
                                    } catch (e: Exception) {
                                        isLoginLoading = false
                                        isLoginFailed = true
                                        val rawErr = e.localizedMessage ?: ""
                                        loginErrorMessage = if (rawErr.contains("badly formatted", ignoreCase = true)) {
                                            "Format email tidak valid. Gunakan format seperti nama@email.com"
                                        } else {
                                            "Terjadi kesalahan saat masuk"
                                        }
                                    }
                                },
                                onForgotPasswordClick = {
                                    isLoginFailed = false
                                    currentScreen = ArenovaScreen.FORGOT_PASSWORD
                                },
                                onRegisterClick = {
                                    isLoginFailed = false
                                    isRegisterFailed = false
                                    currentScreen = ArenovaScreen.REGISTER
                                }
                            )
                        }

                        ArenovaScreen.REGISTER -> {
                            RegisterScreen(
                                isError = isRegisterFailed,
                                errorMessage = registerErrorMessage,
                                isLoading = isRegisterLoading,
                                onBackClick = {
                                    isRegisterFailed = false
                                    currentScreen = ArenovaScreen.LOGIN
                                },
                                onLoginClick = {
                                    isRegisterFailed = false
                                    currentScreen = ArenovaScreen.LOGIN
                                },
                                onRegisterSuccess = { nama, email, pass ->
                                    val trimmedNama = nama.trim()
                                    val trimmedEmail = email.trim()
                                    val trimmedPass = pass.trim()

                                    isRegisterLoading = true
                                    isRegisterFailed = false

                                    try {
                                        val auth = FirebaseAuth.getInstance()
                                        auth.createUserWithEmailAndPassword(trimmedEmail, trimmedPass)
                                            .addOnCompleteListener { task ->
                                                if (task.isSuccessful) {
                                                    val firebaseUser = auth.currentUser
                                                    val uid = firebaseUser?.uid ?: ""

                                                    try {
                                                        val profileUpdates = UserProfileChangeRequest.Builder()
                                                            .setDisplayName(trimmedNama)
                                                            .build()
                                                        firebaseUser?.updateProfile(profileUpdates)
                                                    } catch (_: Exception) {}

                                                    val newUser = UserModel(
                                                        uid = uid,
                                                        fullName = trimmedNama,
                                                        email = trimmedEmail,
                                                        photoUrl = "",
                                                        isBookingReminderEnabled = true,
                                                        isPromoInfoEnabled = false,
                                                        role = "member",
                                                        arenaPoints = 250,
                                                        totalMatches = 0,
                                                        createdAt = System.currentTimeMillis()
                                                    )

                                                    try {
                                                        val db = FirebaseFirestore.getInstance()
                                                        db.collection("users").document(uid).set(newUser.toMap())
                                                            .addOnCompleteListener { _ ->
                                                                isRegisterLoading = false
                                                                isRegisterFailed = false
                                                                isLoginFailed = false
                                                                registeredEmail = trimmedEmail
                                                                registeredPassword = trimmedPass
                                                                currentUserName = trimmedNama
                                                                currentUserEmail = trimmedEmail
                                                                currentUserPhotoUrl = ""
                                                                isBookingReminderEnabled = true
                                                                isPromoInfoEnabled = false

                                                                Toast.makeText(
                                                                    context,
                                                                    "Pendaftaran berhasil! Selamat datang di Arenova.",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()

                                                                currentScreen = ArenovaScreen.REGISTER_SUCCESS
                                                            }
                                                    } catch (_: Exception) {
                                                        isRegisterLoading = false
                                                        isRegisterFailed = false
                                                        isLoginFailed = false
                                                        registeredEmail = trimmedEmail
                                                        registeredPassword = trimmedPass
                                                        currentUserName = trimmedNama
                                                        currentUserEmail = trimmedEmail
                                                        currentUserPhotoUrl = ""
                                                        isBookingReminderEnabled = true
                                                        isPromoInfoEnabled = false
                                                        currentScreen = ArenovaScreen.REGISTER_SUCCESS
                                                    }
                                                } else {
                                                    isRegisterLoading = false
                                                    isRegisterFailed = true
                                                    val ex = task.exception
                                                    val rawMsg = ex?.localizedMessage ?: ""
                                                    registerErrorMessage = when {
                                                        ex is FirebaseAuthUserCollisionException ||
                                                                rawMsg.contains("already in use", ignoreCase = true) ->
                                                            "Email sudah terdaftar. Silakan gunakan email lain atau masuk."
                                                        ex is FirebaseAuthWeakPasswordException ||
                                                                rawMsg.contains("password", ignoreCase = true) ->
                                                            "Kata sandi terlalu lemah. Gunakan minimal 6 karakter."
                                                        rawMsg.contains("network", ignoreCase = true) ->
                                                            "Gagal terhubung: Periksa koneksi internet Anda."
                                                        else -> rawMsg.ifBlank { "Gagal melakukan registrasi" }
                                                    }
                                                }
                                            }
                                    } catch (e: Exception) {
                                        isRegisterLoading = false
                                        isRegisterFailed = true
                                        registerErrorMessage = e.localizedMessage ?: "Terjadi kesalahan saat pendaftaran"
                                    }
                                },
                                onSupportClick = {
                                    previousScreen = ArenovaScreen.REGISTER
                                    currentScreen = ArenovaScreen.HELP
                                }
                            )
                        }

                        ArenovaScreen.REGISTER_SUCCESS -> {
                            RegisterSuccessScreen(
                                onLoginClick = {
                                    Toast.makeText(
                                        context,
                                        "Selamat datang di Arenova, $currentUserName!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    currentScreen = ArenovaScreen.DASHBOARD
                                },
                                onHelpClick = {
                                    previousScreen = ArenovaScreen.REGISTER_SUCCESS
                                    currentScreen = ArenovaScreen.HELP
                                }
                            )
                        }

                        ArenovaScreen.FORGOT_PASSWORD -> {
                            ForgotPasswordScreen(
                                onBackClick = {
                                    currentScreen = ArenovaScreen.LOGIN
                                },
                                onLoginClick = {
                                    currentScreen = ArenovaScreen.LOGIN
                                },
                                onRegisterClick = {
                                    isRegisterFailed = false
                                    currentScreen = ArenovaScreen.REGISTER
                                },
                                onSendCodeClick = { emailSent, onNotRegistered ->
                                    val trimmed = emailSent.trim()
                                    try {
                                        FirebaseAuth.getInstance()
                                            .sendPasswordResetEmail(trimmed)
                                            .addOnSuccessListener {
                                                onNotRegistered(false)
                                                resetEmailTarget = trimmed
                                                Toast.makeText(
                                                    context,
                                                    "Tautan reset kata sandi telah dikirim ke $trimmed. Silakan cek kotak masuk atau spam email Anda.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                                currentScreen = ArenovaScreen.LOGIN
                                            }
                                            .addOnFailureListener { ex ->
                                                val msg = ex.localizedMessage.orEmpty()
                                                if (msg.contains("no user record", ignoreCase = true) ||
                                                    msg.contains("USER_NOT_FOUND", ignoreCase = true)
                                                ) {
                                                    onNotRegistered(true)
                                                } else {
                                                    onNotRegistered(false)
                                                    Toast.makeText(
                                                        context,
                                                        msg.ifBlank { "Gagal mengirim tautan reset kata sandi" },
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                    } catch (e: Exception) {
                                        onNotRegistered(false)
                                        Toast.makeText(
                                            context,
                                            e.localizedMessage ?: "Gagal terhubung ke layanan autentikasi",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                onProfileClick = {
                                    Toast.makeText(
                                        context,
                                        "Pusat Akun Arenova",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }

                        ArenovaScreen.OTP_VERIFICATION -> {
                            OtpVerificationScreen(
                                email = if (resetEmailTarget.isNotBlank()) resetEmailTarget else "user@email.com",
                                onBackClick = {
                                    currentScreen = ArenovaScreen.FORGOT_PASSWORD
                                },
                                onChangeEmailClick = {
                                    currentScreen = ArenovaScreen.FORGOT_PASSWORD
                                },
                                onResendCodeClick = {
                                    Toast.makeText(
                                        context,
                                        "Kode verifikasi baru telah dikirimkan ke email",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onVerificationSuccess = { _ ->
                                    Toast.makeText(
                                        context,
                                        "Verifikasi Berhasil! Silakan atur sandi baru.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    currentScreen = ArenovaScreen.RESET_PASSWORD
                                },
                                onProfileClick = {
                                    Toast.makeText(
                                        context,
                                        "Pusat Akun Arenova",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }

                        ArenovaScreen.RESET_PASSWORD -> {
                            ResetPasswordScreen(
                                onBackClick = {
                                    currentScreen = ArenovaScreen.OTP_VERIFICATION
                                },
                                onPasswordResetSuccess = { newPassword ->
                                    registeredPassword = newPassword
                                    currentScreen = ArenovaScreen.PASSWORD_CHANGED_SUCCESS
                                },
                                onProfileClick = {
                                    Toast.makeText(
                                        context,
                                        "Pusat Akun Arenova",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }

                        ArenovaScreen.PASSWORD_CHANGED_SUCCESS -> {
                            PasswordChangedSuccessScreen(
                                onLoginClick = {
                                    Toast.makeText(
                                        context,
                                        "Silakan masuk dengan sandi baru Anda",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    currentScreen = ArenovaScreen.LOGIN
                                },
                                onHelpClick = {
                                    previousScreen = ArenovaScreen.PASSWORD_CHANGED_SUCCESS
                                    currentScreen = ArenovaScreen.HELP
                                }
                            )
                        }

                        ArenovaScreen.DASHBOARD -> {
                            DashboardScreen(
                                userName = currentUserName,
                                onCategoryClick = { category ->
                                    when {
                                        category.equals("Badminton", ignoreCase = true) -> {
                                            currentScreen = ArenovaScreen.BADMINTON_LIST
                                        }
                                        category.equals("Futsal", ignoreCase = true) -> {
                                            currentScreen = ArenovaScreen.FUTSAL_LIST
                                        }
                                        category.equals("Mini Soccer", ignoreCase = true) -> {
                                            currentScreen = ArenovaScreen.MINI_SOCCER_LIST
                                        }
                                        category.equals("Padel", ignoreCase = true) -> {
                                            currentScreen = ArenovaScreen.PADEL_LIST
                                        }
                                        else -> {
                                            Toast.makeText(
                                                context,
                                                "Membuka daftar lapangan $category",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                onHistoryClick = {
                                    currentScreen = ArenovaScreen.BOOKING_HISTORY
                                },
                                onNotificationClick = {
                                    openNotificationsFrom(ArenovaScreen.DASHBOARD)
                                },
                                onProfileClick = {
                                    currentScreen = ArenovaScreen.PROFILE
                                }
                            )
                        }

                        ArenovaScreen.BADMINTON_LIST -> {
                            BadmintonListScreen(
                                remoteCourts = badmintonCourts,
                                onBackClick = {
                                    currentScreen = ArenovaScreen.DASHBOARD
                                },
                                onNotificationClick = {
                                    openNotificationsFrom(ArenovaScreen.BADMINTON_LIST)
                                },
                                onBookCourtClick = { court ->
                                    selectedCourtDetail = CourtDetailItem(
                                        id = court.id,
                                        name = court.name,
                                        sportType = "Badminton",
                                        courtTag = "INDOOR COURT ${court.id}",
                                        location = court.location,
                                        price = court.price,
                                        rating = court.starRating,
                                        reviewCount = "128 Ulasan",
                                        imageRes = court.imageRes,
                                        description = "Lapangan bulutangkis berstandar PBSI dengan material vinyl interlock berkualitas tinggi yang meredam benturan sendi secara optimal. Dilengkapi dengan tata lampu LED anti-glare 800 lux, sirkulasi udara sejuk, ruang ganti privat, serta kantin dengan koneksi WiFi berkecepatan tinggi.",
                                        courtSize = "13.4 x 6.1 Meter"
                                    )
                                    previousScreen = ArenovaScreen.BADMINTON_LIST
                                    currentScreen = ArenovaScreen.COURT_DETAIL
                                },
                                onTabSelected = ::navigateByDashboardTab
                            )
                        }

                        ArenovaScreen.FUTSAL_LIST -> {
                            FutsalListScreen(
                                remoteCourts = futsalCourts,
                                onBackClick = {
                                    currentScreen = ArenovaScreen.DASHBOARD
                                },
                                onNotificationClick = {
                                    openNotificationsFrom(ArenovaScreen.FUTSAL_LIST)
                                },
                                onBookCourtClick = { court ->
                                    selectedCourtDetail = CourtDetailItem(
                                        id = court.id,
                                        name = court.name,
                                        sportType = "Futsal",
                                        courtTag = "INDOOR COURT A",
                                        location = court.location,
                                        price = court.price,
                                        rating = court.starRating,
                                        reviewCount = "128 Ulasan",
                                        imageRes = court.imageRes,
                                        description = "Lapangan berstandar turnamen nasional dengan material vinyl interlock berkualitas tinggi yang meredam benturan lutut secara optimal. Dilengkapi dengan tata lampu LED anti-glare 800 lux, sirkulasi udara sejuk, ruang ganti privat, serta kantin dengan koneksi WiFi berkecepatan tinggi.",
                                        courtSize = "25 x 15 Meter"
                                    )
                                    previousScreen = ArenovaScreen.FUTSAL_LIST
                                    currentScreen = ArenovaScreen.COURT_DETAIL
                                },
                                onTabSelected = ::navigateByDashboardTab
                            )
                        }

                        ArenovaScreen.MINI_SOCCER_LIST -> {
                            MiniSoccerListScreen(
                                remoteCourts = miniSoccerCourts,
                                onBackClick = {
                                    currentScreen = ArenovaScreen.DASHBOARD
                                },
                                onNotificationClick = {
                                    openNotificationsFrom(ArenovaScreen.MINI_SOCCER_LIST)
                                },
                                onBookCourtClick = { court ->
                                    selectedCourtDetail = CourtDetailItem(
                                        id = court.id,
                                        name = court.name,
                                        sportType = "Mini Soccer",
                                        courtTag = "OUTDOOR TURF A",
                                        location = court.location,
                                        price = court.price,
                                        rating = court.starRating,
                                        reviewCount = "128 Ulasan",
                                        imageRes = court.imageRes,
                                        description = "Lapangan mini soccer berstandar internasional dengan rumput sintetis bersertifikasi yang empuk dan aman untuk pergerakan pemain. Dilengkapi lampu sorot stadion terang, area duduk tribun, dan ruang ganti higienis.",
                                        courtSize = "50 x 30 Meter"
                                    )
                                    previousScreen = ArenovaScreen.MINI_SOCCER_LIST
                                    currentScreen = ArenovaScreen.COURT_DETAIL
                                },
                                onTabSelected = ::navigateByDashboardTab
                            )
                        }

                        ArenovaScreen.PADEL_LIST -> {
                            PadelListScreen(
                                remoteCourts = padelCourts,
                                onBackClick = {
                                    currentScreen = ArenovaScreen.DASHBOARD
                                },
                                onNotificationClick = {
                                    openNotificationsFrom(ArenovaScreen.PADEL_LIST)
                                },
                                onBookCourtClick = { court ->
                                    selectedCourtDetail = CourtDetailItem(
                                        id = court.id,
                                        name = court.name,
                                        sportType = "Padel",
                                        courtTag = "PANORAMIC GLASS",
                                        location = court.location,
                                        price = court.price,
                                        rating = court.starRating,
                                        reviewCount = "128 Ulasan",
                                        imageRes = court.imageRes,
                                        description = "Lapangan padel tipe panoramic court dengan kaca tempered ultra-clear berstandar resmi WPT. Karpet monofilamen berdensitas tinggi memberikan pantulan bola stabil dan cengkeraman optimal.",
                                        courtSize = "20 x 10 Meter"
                                    )
                                    previousScreen = ArenovaScreen.PADEL_LIST
                                    currentScreen = ArenovaScreen.COURT_DETAIL
                                },
                                onTabSelected = ::navigateByDashboardTab
                            )
                        }

                        ArenovaScreen.COURT_DETAIL -> {
                            CourtDetailScreen(
                                court = selectedCourtDetail,
                                onBackClick = {
                                    currentScreen = previousScreen
                                },
                                onShareClick = {
                                    // Handled inside screen
                                },
                                onSelectScheduleClick = { _ ->
                                    currentScreen = ArenovaScreen.SCHEDULE_SELECTION
                                }
                            )
                        }

                        ArenovaScreen.SCHEDULE_SELECTION -> {
                            var scheduleCheckDate by remember(selectedCourtDetail.id, selectedCourtDetail.name) {
                                mutableStateOf("")
                            }
                            var bookedHours by remember(selectedCourtDetail.id, selectedCourtDetail.name) {
                                mutableStateOf<Set<Int>>(emptySet())
                            }
                            var isLoadingAvailability by remember(selectedCourtDetail.id, selectedCourtDetail.name) {
                                mutableStateOf(false)
                            }

                            LaunchedEffect(
                                selectedCourtDetail.name,
                                selectedCourtDetail.sportType,
                                scheduleCheckDate,
                                bookingHistoryList
                            ) {
                                if (scheduleCheckDate.isNotBlank()) {
                                    isLoadingAvailability = true
                                    BookingRepository.fetchBookedHours(
                                        courtName = selectedCourtDetail.name,
                                        sportType = selectedCourtDetail.sportType,
                                        date = scheduleCheckDate,
                                        localBookings = bookingHistoryList
                                    ) { occupied ->
                                        bookedHours = occupied
                                        isLoadingAvailability = false
                                    }
                                }
                            }

                            ScheduleSelectionScreen(
                                court = selectedCourtDetail,
                                bookedHours = bookedHours,
                                isLoadingAvailability = isLoadingAvailability,
                                onDateSelected = { selectedDateStr ->
                                    scheduleCheckDate = selectedDateStr
                                },
                                onBackClick = {
                                    currentScreen = ArenovaScreen.COURT_DETAIL
                                },
                                onProceedClick = { courtItem, date, timeSlot, _, total ->
                                    selectedCourtDetail = courtItem
                                    bookingDate = date
                                    bookingTimeSlot = timeSlot
                                    bookingTotalPrice = total
                                    previousScreen = ArenovaScreen.SCHEDULE_SELECTION
                                    currentScreen = ArenovaScreen.PAYMENT_METHOD
                                }
                            )
                        }

                        ArenovaScreen.PAYMENT_METHOD -> {
                            PaymentMethodScreen(
                                court = selectedCourtDetail,
                                bookingDate = bookingDate,
                                bookingTime = bookingTimeSlot,
                                totalPrice = bookingTotalPrice,
                                onBackClick = {
                                    currentScreen = ArenovaScreen.SCHEDULE_SELECTION
                                },
                                onHelpClick = {
                                    previousScreen = ArenovaScreen.PAYMENT_METHOD
                                    currentScreen = ArenovaScreen.HELP
                                },
                                onProceedQris = {
                                    pendingQrisTransaction = QrisGenerator.createTransaction(
                                        courtName = selectedCourtDetail.name,
                                        courtTag = selectedCourtDetail.courtTag,
                                        amountText = bookingTotalPrice
                                    )
                                    currentScreen = ArenovaScreen.SCAN_QRIS
                                },
                                onPaymentSuccess = { method ->
                                    val docId = "bk_${System.currentTimeMillis()}"
                                    val newStatus = if (method == PaymentMethodType.CASH) {
                                        BookingStatus.MENUNGGU
                                    } else {
                                        BookingStatus.TERKONFIRMASI
                                    }
                                    val newItem = createBookingItem(
                                        docId = docId,
                                        bookingCode = "ARN-${System.currentTimeMillis().toString().takeLast(6)}",
                                        status = newStatus,
                                        paymentMethodTitle = method.title
                                    )
                                    bookingHistoryList = listOf(newItem) + bookingHistoryList
                                    BookingRepository.saveBooking(newItem)
                                    Toast.makeText(
                                        context,
                                        "Pembayaran via ${method.title} berhasil dikonfirmasi! Booking Anda telah aktif.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    currentScreen = ArenovaScreen.BOOKING_HISTORY
                                }
                            )
                        }

                        ArenovaScreen.SCAN_QRIS -> {
                            val activeTx = pendingQrisTransaction ?: QrisGenerator.createTransaction(
                                courtName = selectedCourtDetail.name,
                                courtTag = selectedCourtDetail.courtTag,
                                amountText = bookingTotalPrice
                            )
                            ScanQrisScreen(
                                transaction = activeTx,
                                onBackClick = {
                                    pendingQrisTransaction = null
                                    currentScreen = ArenovaScreen.PAYMENT_METHOD
                                },
                                onHelpClick = {
                                    previousScreen = ArenovaScreen.SCAN_QRIS
                                    currentScreen = ArenovaScreen.HELP
                                },
                                onChangeMethodClick = {
                                    pendingQrisTransaction = null
                                    currentScreen = ArenovaScreen.PAYMENT_METHOD
                                },
                                onQrScanned = { _ ->
                                    val confirmedItem = createBookingItem(
                                        docId = activeTx.bookingId,
                                        bookingCode = activeTx.bookingCode,
                                        status = BookingStatus.TERKONFIRMASI,
                                        paymentMethodTitle = PaymentMethodType.QRIS.title
                                    )
                                    if (bookingHistoryList.none { it.id == confirmedItem.id }) {
                                        bookingHistoryList = listOf(confirmedItem) + bookingHistoryList
                                    }
                                    BookingRepository.saveBooking(confirmedItem)
                                    pendingQrisTransaction = null
                                    Toast.makeText(
                                        context,
                                        "QRIS berhasil dipindai! Pembayaran terkonfirmasi & booking Anda telah aktif.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    currentScreen = ArenovaScreen.BOOKING_HISTORY
                                }
                            )
                        }

                        ArenovaScreen.BOOKING_HISTORY -> {
                            LaunchedEffect(Unit) {
                                val uid = currentUid()
                                if (uid.isNotBlank()) {
                                    refreshUserBookingsFromFirestore(uid)
                                }
                            }

                            BookingHistoryScreen(
                                bookings = bookingHistoryList,
                                isLoading = isLoadingBookings,
                                onNotificationClick = {
                                    openNotificationsFrom(ArenovaScreen.BOOKING_HISTORY)
                                },
                                onCancelBooking = { target ->
                                    bookingHistoryList = bookingHistoryList.map { item ->
                                        if (item.id == target.id) {
                                            item.copy(status = BookingStatus.DIBATALKAN)
                                        } else {
                                            item
                                        }
                                    }
                                    BookingRepository.updateBookingStatus(
                                        bookingId = target.id,
                                        status = BookingStatus.DIBATALKAN
                                    )
                                    Toast.makeText(
                                        context,
                                        "Booking ${target.displayTitle} telah dibatalkan",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onTabSelected = ::navigateByDashboardTab
                            )
                        }

                        ArenovaScreen.NOTIFICATIONS -> {
                            val notifications = remember(
                                bookingHistoryList,
                                isPromoInfoEnabled,
                                readNotificationIds
                            ) {
                                buildUserNotifications(
                                    bookings = bookingHistoryList,
                                    isPromoEnabled = isPromoInfoEnabled,
                                    readIds = readNotificationIds
                                )
                            }
                            NotificationScreen(
                                notifications = notifications,
                                onBackClick = {
                                    currentScreen = previousScreen
                                },
                                onMarkAllReadClick = {
                                    readNotificationIds = readNotificationIds + notifications.map { it.id }
                                },
                                onNotificationItemClick = { item ->
                                    readNotificationIds = readNotificationIds + item.id
                                    if (item.isBookingRelated) {
                                        currentScreen = ArenovaScreen.BOOKING_HISTORY
                                    }
                                }
                            )
                        }

                        ArenovaScreen.PROFILE -> {
                            LaunchedEffect(Unit) {
                                val uid = try {
                                    FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                                } catch (_: Exception) {
                                    ""
                                }
                                syncUserProfileFromFirestore(uid)
                            }

                            val activeEmail = currentUserEmail.ifBlank {
                                try {
                                    FirebaseAuth.getInstance().currentUser?.email.orEmpty()
                                } catch (_: Exception) {
                                    ""
                                }.ifBlank { registeredEmail.ifBlank { "user@email.com" } }
                            }

                            ProfileScreen(
                                userName = currentUserName,
                                userEmail = activeEmail,
                                userPhotoUrl = currentUserPhotoUrl,
                                activeBookingCount = bookingHistoryList.count { it.status.isActive },
                                onBackClick = {
                                    currentScreen = ArenovaScreen.DASHBOARD
                                },
                                onNotificationClick = {
                                    openNotificationsFrom(ArenovaScreen.PROFILE)
                                },
                                onEditProfileClick = {
                                    editProfileSuccessMsg = null
                                    editProfileErrorMsg = null
                                    selectedProfilePhotoUri = null
                                    currentScreen = ArenovaScreen.EDIT_PROFILE
                                },
                                onBookingHistoryClick = {
                                    currentScreen = ArenovaScreen.BOOKING_HISTORY
                                },
                                onSettingsClick = {
                                    currentScreen = ArenovaScreen.SETTINGS
                                },
                                onChangePhotoClick = {
                                    editProfileSuccessMsg = null
                                    editProfileErrorMsg = null
                                    selectedProfilePhotoUri = null
                                    currentScreen = ArenovaScreen.EDIT_PROFILE
                                },
                                onLogoutClick = {
                                    logoutToLogin()
                                },
                                onTabSelected = ::navigateByDashboardTab
                            )
                        }

                        ArenovaScreen.EDIT_PROFILE -> {
                            LaunchedEffect(Unit) {
                                val uid = try {
                                    FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                                } catch (_: Exception) {
                                    ""
                                }
                                syncUserProfileFromFirestore(uid)
                            }

                            val activeEmail = currentUserEmail.ifBlank {
                                try {
                                    FirebaseAuth.getInstance().currentUser?.email.orEmpty()
                                } catch (_: Exception) {
                                    ""
                                }.ifBlank { registeredEmail.ifBlank { "user@email.com" } }
                            }

                            EditProfileScreen(
                                userName = currentUserName,
                                userEmail = activeEmail,
                                userPhotoUrl = currentUserPhotoUrl,
                                selectedPhotoUri = selectedProfilePhotoUri,
                                isSaving = isSavingProfile,
                                isUploadingPhoto = isUploadingProfilePhoto,
                                saveSuccessMessage = editProfileSuccessMsg,
                                saveErrorMessage = editProfileErrorMsg,
                                onClearMessages = {
                                    editProfileSuccessMsg = null
                                    editProfileErrorMsg = null
                                },
                                onBackClick = {
                                    editProfileSuccessMsg = null
                                    editProfileErrorMsg = null
                                    selectedProfilePhotoUri = null
                                    currentScreen = ArenovaScreen.PROFILE
                                },
                                onNotificationClick = {
                                    openNotificationsFrom(ArenovaScreen.EDIT_PROFILE)
                                },
                                onSettingsClick = {
                                    currentScreen = ArenovaScreen.SETTINGS
                                },
                                onAvatarPresetSelected = { presetKey ->
                                    val uid = currentUid()
                                    currentUserPhotoUrl = presetKey
                                    selectedProfilePhotoUri = null
                                    editProfileErrorMsg = null
                                    UserRepository.updateAvatarPreset(
                                        uid = uid,
                                        presetKey = presetKey
                                    ) { success, errMsg ->
                                        if (success) {
                                            editProfileSuccessMsg = "Warna avatar profil berhasil diperbarui"
                                            Toast.makeText(
                                                context,
                                                "Avatar profil diperbarui",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            editProfileErrorMsg = errMsg ?: "Gagal menyimpan avatar"
                                        }
                                    }
                                },
                                onPhotoSelected = { uri ->
                                    selectedProfilePhotoUri = uri
                                    val uid = try {
                                        FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                                    } catch (_: Exception) {
                                        ""
                                    }
                                    if (uid.isBlank()) {
                                        editProfileErrorMsg = "Masuk dengan akun terdaftar untuk mengunggah foto profil ke Firebase"
                                        Toast.makeText(
                                            context,
                                            editProfileErrorMsg,
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        isUploadingProfilePhoto = true
                                        editProfileErrorMsg = null
                                        editProfileSuccessMsg = null
                                        UserRepository.uploadProfilePhoto(
                                            context = context,
                                            uid = uid,
                                            imageUri = uri
                                        ) { success, downloadUrl, errorMsg ->
                                            isUploadingProfilePhoto = false
                                            if (success && !downloadUrl.isNullOrBlank()) {
                                                currentUserPhotoUrl = downloadUrl
                                                selectedProfilePhotoUri = null
                                                editProfileSuccessMsg = "Foto profil berhasil diperbarui"
                                                Toast.makeText(
                                                    context,
                                                    "Foto profil berhasil diunggah",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                editProfileErrorMsg = errorMsg ?: "Gagal mengunggah foto profil"
                                                Toast.makeText(
                                                    context,
                                                    editProfileErrorMsg,
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                onSaveClick = { newName, newEmail, newPassword ->
                                    val trimmedName = newName.trim()
                                    val trimmedEmail = newEmail.trim()
                                    val trimmedPassword = newPassword.trim()

                                    isSavingProfile = true
                                    editProfileErrorMsg = null
                                    editProfileSuccessMsg = null

                                    UserRepository.updateUserProfile(
                                        fullName = trimmedName,
                                        email = trimmedEmail,
                                        newPassword = trimmedPassword
                                    ) { success, message ->
                                        isSavingProfile = false
                                        if (success) {
                                            if (trimmedName.isNotBlank()) {
                                                currentUserName = trimmedName
                                            }
                                            val activeAuthEmail = try {
                                                FirebaseAuth.getInstance().currentUser?.email
                                            } catch (_: Exception) {
                                                null
                                            }
                                            if (!activeAuthEmail.isNullOrBlank()) {
                                                currentUserEmail = activeAuthEmail
                                                registeredEmail = activeAuthEmail
                                            } else if (trimmedEmail.isNotBlank()) {
                                                currentUserEmail = trimmedEmail
                                                registeredEmail = trimmedEmail
                                            }
                                            if (trimmedPassword.isNotBlank()) {
                                                registeredPassword = trimmedPassword
                                            }
                                            editProfileSuccessMsg = message
                                            Toast.makeText(
                                                context,
                                                message,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            editProfileErrorMsg = message
                                            Toast.makeText(
                                                context,
                                                message,
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                },
                                onLogoutClick = {
                                    logoutToLogin()
                                },
                                onTabSelected = ::navigateByDashboardTab
                            )
                        }

                        ArenovaScreen.SETTINGS -> {
                            LaunchedEffect(Unit) {
                                val uid = try {
                                    FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                                } catch (_: Exception) {
                                    ""
                                }
                                syncUserProfileFromFirestore(uid)
                            }

                            SettingsScreen(
                                isBookingReminderEnabled = isBookingReminderEnabled,
                                isPromoInfoEnabled = isPromoInfoEnabled,
                                onBookingReminderChange = { enabled ->
                                    isBookingReminderEnabled = enabled
                                    val uid = try {
                                        FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                                    } catch (_: Exception) {
                                        ""
                                    }
                                    if (uid.isNotBlank()) {
                                        UserRepository.updateNotificationSetting(
                                            uid = uid,
                                            field = "isBookingReminderEnabled",
                                            enabled = enabled
                                        ) { success, err ->
                                            if (!success && !err.isNullOrBlank()) {
                                                Toast.makeText(
                                                    context,
                                                    "Gagal menyimpan pengaturan: $err",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                onPromoInfoChange = { enabled ->
                                    isPromoInfoEnabled = enabled
                                    val uid = try {
                                        FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                                    } catch (_: Exception) {
                                        ""
                                    }
                                    if (uid.isNotBlank()) {
                                        UserRepository.updateNotificationSetting(
                                            uid = uid,
                                            field = "isPromoInfoEnabled",
                                            enabled = enabled
                                        ) { success, err ->
                                            if (!success && !err.isNullOrBlank()) {
                                                Toast.makeText(
                                                    context,
                                                    "Gagal menyimpan pengaturan: $err",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                onBackClick = {
                                    currentScreen = ArenovaScreen.PROFILE
                                },
                                onProfileClick = {
                                    currentScreen = ArenovaScreen.PROFILE
                                },
                                onHelpClick = {
                                    previousScreen = ArenovaScreen.SETTINGS
                                    currentScreen = ArenovaScreen.HELP
                                },
                                onTermsClick = {
                                    previousScreen = ArenovaScreen.SETTINGS
                                    currentScreen = ArenovaScreen.TERMS_AND_CONDITIONS
                                },
                                onPrivacyClick = {
                                    previousScreen = ArenovaScreen.SETTINGS
                                    currentScreen = ArenovaScreen.PRIVACY_POLICY
                                },
                                onLogoutClick = {
                                    logoutToLogin()
                                }
                            )
                        }

                        ArenovaScreen.HELP -> {
                            HelpScreen(
                                onBackClick = {
                                    currentScreen = previousScreen
                                },
                                onProfileClick = {
                                    currentScreen = ArenovaScreen.PROFILE
                                }
                            )
                        }

                        ArenovaScreen.TERMS_AND_CONDITIONS -> {
                            TermsAndConditionsScreen(
                                onBackClick = {
                                    currentScreen = previousScreen
                                },
                                onProfileClick = {
                                    currentScreen = ArenovaScreen.PROFILE
                                }
                            )
                        }

                        ArenovaScreen.PRIVACY_POLICY -> {
                            PrivacyPolicyScreen(
                                onBackClick = {
                                    currentScreen = previousScreen
                                },
                                onProfileClick = {
                                    currentScreen = ArenovaScreen.PROFILE
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainAppPreview() {
    ArenovaTheme {
        ArenovaSplashScreen(onNavigateNext = {})
    }
}