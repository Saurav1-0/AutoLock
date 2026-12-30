package com.example.autolock

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class BtDeviceItem(
    val name: String,
    val address: String,
    val isConnected: Boolean
)

data class TrustedDeviceEntry(
    val address: String,
    val name: String,
    val isConnected: Boolean,
    val isPaired: Boolean
)

enum class AppLockMode(val prefValue: String) {
    NONE("NONE"),
    DEVICE("DEVICE"),
    CUSTOM_PIN("CUSTOM_PIN");

    companion object {
        fun fromPref(value: String?): AppLockMode {
            return entries.find { it.prefValue == value } ?: NONE
        }
    }
}

enum class AppThemeMode(val prefValue: String, val label: String) {
    SYSTEM("SYSTEM", "System"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromPref(value: String?): AppThemeMode {
            return entries.find { it.prefValue == value } ?: SYSTEM
        }
    }
}

@Immutable
private data class GlassPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val card: Color,
    val cardStrong: Color,
    val pill: Color,
    val rim: Color,
    val primary: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val mutedIcon: Color
)

private val LightGlassPalette = GlassPalette(
    isDark = false,
    bgTop = Color(0xFFF3F6FA),
    bgMid = Color(0xFFECF3F1),
    bgBottom = Color(0xFFF5F7FA),
    card = Color(0xCCFFFFFF),
    cardStrong = Color(0xEBFFFFFF),
    pill = Color(0xFFE4EAEF),
    rim = Color(0xE6FFFFFF),
    primary = Color(0xFF059669),
    primarySoft = Color(0x1E059669),
    onPrimary = Color(0xFFFFFFFF),
    warning = Color(0xFFD97706),
    warningSoft = Color(0x1ED97706),
    danger = Color(0xFFDC2626),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF64748B),
    mutedIcon = Color(0xFF94A3B8)
)

private val DarkGlassPalette = GlassPalette(
    isDark = true,
    bgTop = Color(0xFF0A0F14),
    bgMid = Color(0xFF0E151B),
    bgBottom = Color(0xFF0A0F14),
    card = Color(0xC7151D26),
    cardStrong = Color(0xE01B2430),
    pill = Color(0xFF1F2A37),
    rim = Color(0x12FFFFFF),
    primary = Color(0xFF34D399),
    primarySoft = Color(0x2434D399),
    onPrimary = Color(0xFF052E16),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0x22FBBF24),
    danger = Color(0xFFF87171),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    mutedIcon = Color(0xFF64748B)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0F766E),
    secondaryContainer = Color(0xFFE6F4F1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFFD97706),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF3F6FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE8EEF3),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF64748B),
    outlineVariant = Color(0xFFCBD5E1)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF0F3D2E),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFF6EE7B7),
    secondaryContainer = Color(0xFF1B2430),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFFBBF24),
    tertiaryContainer = Color(0xFF3B2806),
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF3B1518),
    onErrorContainer = Color(0xFFFECACA),
    background = Color(0xFF0A0F14),
    surface = Color(0xFF151D26),
    surfaceVariant = Color(0xFF1F2A37),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF94A3B8),
    outlineVariant = Color(0xFF283444)
)

private const val PREFS_NAME = "bt_lock_prefs"
private const val KEY_TRUSTED_MACS = "trusted_macs"
private const val KEY_TRUSTED_NAMES = "trusted_names"
private const val KEY_LOCK_ENABLED = "lock_enabled"
private const val KEY_LEGACY_TARGET_MAC = "target_mac"
private const val KEY_LEGACY_TARGET_NAME = "target_name"

private const val KEY_APP_LOCK_MODE = "app_lock_mode"
private const val KEY_ALLOW_BIO_WITH_CUSTOM = "app_lock_bio_with_custom"
private const val KEY_CUSTOM_ALGO = "custom_lock_algo"
private const val KEY_CUSTOM_SALT = "custom_lock_salt"
private const val KEY_CUSTOM_HASH = "custom_lock_hash"
private const val PBKDF2_ITERATIONS = 65536

private const val KEY_UI_THEME_MODE = "ui_theme_mode"
private const val KEY_UI_SHOW_MAC = "ui_show_mac"

class MainActivity : FragmentActivity() {

    private lateinit var prefs: SharedPreferences

    private var hasAcceptedLegal by mutableStateOf(false)
    private var appLockMode by mutableStateOf(AppLockMode.NONE)
    private var allowBiometricWithCustom by mutableStateOf(false)
    private var themeMode by mutableStateOf(AppThemeMode.SYSTEM)
    private var showMacAddresses by mutableStateOf(false)

    private var isUnlocked by mutableStateOf(false)
    private var isActivityResumed by mutableStateOf(false)
    private var hasWindowFocusState by mutableStateOf(false)
    private var lockSessionId by mutableIntStateOf(0)
    private var lastPromptedSession by mutableIntStateOf(-1)
    private var resumeTick by mutableIntStateOf(0)

    private var suppressNextAutoLock = false
    private var pendingDeviceAuthSuccess: (() -> Unit)? = null
    private var pendingDeviceAuthError: ((String) -> Unit)? = null

    private val credentialFallbackLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val onSuccess = pendingDeviceAuthSuccess
        val onError = pendingDeviceAuthError
        pendingDeviceAuthSuccess = null
        pendingDeviceAuthError = null
        if (result.resultCode == Activity.RESULT_OK) {
            onSuccess?.invoke()
        } else {
            onError?.invoke("Verification canceled. Tap Unlock to try again.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(false)
        }

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        hasAcceptedLegal = hasAcceptedCurrentLegal(prefs)
        appLockMode = AppLockMode.fromPref(prefs.getString(KEY_APP_LOCK_MODE, null))
        allowBiometricWithCustom = prefs.getBoolean(KEY_ALLOW_BIO_WITH_CUSTOM, false)
        themeMode = AppThemeMode.fromPref(prefs.getString(KEY_UI_THEME_MODE, null))
        showMacAddresses = prefs.getBoolean(KEY_UI_SHOW_MAC, false)

        if (savedInstanceState != null) {
            isUnlocked = savedInstanceState.getBoolean("state_unlocked", false)
            lockSessionId = savedInstanceState.getInt("state_lock_session", 0)
            lastPromptedSession = savedInstanceState.getInt("state_last_prompted", -1)
        } else {
            isUnlocked = false
        }

        setContent {
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val palette = if (isDark) DarkGlassPalette else LightGlassPalette

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            MaterialTheme(colorScheme = if (isDark) DarkColors else LightColors) {
                when {
                    !hasAcceptedLegal -> {
                        LegalAcceptanceScreen(
                            onAccept = {
                                saveLegalAcceptance(prefs)
                                hasAcceptedLegal = true
                            },
                            onDecline = {
                                finishAffinity()
                            }
                        )
                    }

                    appLockMode == AppLockMode.NONE -> {
                        FirstTimeSecuritySetupScreen(
                            palette = palette,
                            resumeTick = resumeTick,
                            onPrepareExternalLaunch = { suppressNextAutoLock = true },
                            onRequestDeviceLock = { onSuccess, onError ->
                                requestDeviceAuthentication(
                                    title = "Set Up AutoLock Protection",
                                    subtitle = "Verify your biometric, PIN, pattern, or password",
                                    biometricOnly = false,
                                    onSuccess = onSuccess,
                                    onError = { _, msg -> onError(msg) }
                                )
                            },
                            onDeviceLockRegistered = {
                                prefs.edit()
                                    .putString(KEY_APP_LOCK_MODE, AppLockMode.DEVICE.prefValue)
                                    .putBoolean(KEY_ALLOW_BIO_WITH_CUSTOM, false)
                                    .remove(KEY_CUSTOM_ALGO)
                                    .remove(KEY_CUSTOM_SALT)
                                    .remove(KEY_CUSTOM_HASH)
                                    .apply()
                                appLockMode = AppLockMode.DEVICE
                                allowBiometricWithCustom = false
                                isUnlocked = true
                                lastPromptedSession = lockSessionId
                            },
                            onCustomPasswordRegistered = { algo, saltB64, hashB64, enableBio ->
                                saveCustomPasswordLock(
                                    prefs = prefs,
                                    algo = algo,
                                    saltB64 = saltB64,
                                    hashB64 = hashB64,
                                    enableBio = enableBio
                                )
                                appLockMode = AppLockMode.CUSTOM_PIN
                                allowBiometricWithCustom = enableBio
                                isUnlocked = true
                                lastPromptedSession = lockSessionId
                            }
                        )
                    }

                    !isUnlocked -> {
                        AppLockScreen(
                            palette = palette,
                            mode = appLockMode,
                            allowBiometricWithCustom = allowBiometricWithCustom,
                            lockSessionId = lockSessionId,
                            resumeTick = resumeTick,
                            isResumed = isActivityResumed,
                            hasWindowFocus = hasWindowFocusState,
                            shouldAutoPrompt = lastPromptedSession != lockSessionId,
                            onMarkPrompted = { lastPromptedSession = lockSessionId },
                            onRequestAuth = { biometricOnly, onSuccess, onUsePassword, onError ->
                                requestDeviceAuthentication(
                                    title = "Unlock AutoLock",
                                    subtitle = if (biometricOnly) {
                                        "Use fingerprint or face to open AutoLock"
                                    } else {
                                        "Verify biometric, PIN, pattern, or password"
                                    },
                                    biometricOnly = biometricOnly,
                                    onSuccess = onSuccess,
                                    onUsePassword = onUsePassword,
                                    onError = onError
                                )
                            },
                            onVerifyCustomPassword = { input ->
                                verifyCustomSecret(prefs, input)
                            },
                            onUnlocked = {
                                isUnlocked = true
                                lastPromptedSession = lockSessionId
                            }
                        )
                    }

                    else -> {
                        AutoLockApp(
                            prefs = prefs,
                            palette = palette,
                            appLockMode = appLockMode,
                            allowBiometricWithCustom = allowBiometricWithCustom,
                            themeMode = themeMode,
                            showMacAddresses = showMacAddresses,
                            resumeTick = resumeTick,
                            onThemeModeChange = { newMode ->
                                themeMode = newMode
                                prefs.edit().putString(KEY_UI_THEME_MODE, newMode.prefValue).apply()
                            },
                            onShowMacChange = { show ->
                                showMacAddresses = show
                                prefs.edit().putBoolean(KEY_UI_SHOW_MAC, show).apply()
                            },
                            onPrepareExternalLaunch = { suppressNextAutoLock = true },
                            onLockAppNow = {
                                isUnlocked = false
                                lockSessionId++
                                lastPromptedSession = lockSessionId
                            },
                            onSwitchToDeviceLock = { onSuccess, onError ->
                                requestDeviceAuthentication(
                                    title = "Switch to Phone Lock",
                                    subtitle = "Verify your phone biometric, PIN, pattern, or password",
                                    biometricOnly = false,
                                    onSuccess = {
                                        prefs.edit()
                                            .putString(KEY_APP_LOCK_MODE, AppLockMode.DEVICE.prefValue)
                                            .putBoolean(KEY_ALLOW_BIO_WITH_CUSTOM, false)
                                            .remove(KEY_CUSTOM_ALGO)
                                            .remove(KEY_CUSTOM_SALT)
                                            .remove(KEY_CUSTOM_HASH)
                                            .apply()
                                        appLockMode = AppLockMode.DEVICE
                                        allowBiometricWithCustom = false
                                        onSuccess()
                                    },
                                    onError = { _, msg -> onError(msg) }
                                )
                            },
                            onSaveCustomPassword = { algo, saltB64, hashB64, enableBio ->
                                saveCustomPasswordLock(
                                    prefs = prefs,
                                    algo = algo,
                                    saltB64 = saltB64,
                                    hashB64 = hashB64,
                                    enableBio = enableBio
                                )
                                appLockMode = AppLockMode.CUSTOM_PIN
                                allowBiometricWithCustom = enableBio
                            },
                            onToggleBiometricWithCustom = { enabled ->
                                prefs.edit()
                                    .putBoolean(KEY_ALLOW_BIO_WITH_CUSTOM, enabled)
                                    .apply()
                                allowBiometricWithCustom = enabled
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        resumeTick++
    }

    override fun onPause() {
        isActivityResumed = false
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        hasWindowFocusState = hasFocus
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            if (suppressNextAutoLock) {
                suppressNextAutoLock = false
            } else if (appLockMode != AppLockMode.NONE) {
                isUnlocked = false
                lockSessionId++
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("state_unlocked", isUnlocked && isChangingConfigurations)
        outState.putInt("state_lock_session", lockSessionId)
        outState.putInt("state_last_prompted", lastPromptedSession)
    }

    private fun requestDeviceAuthentication(
        title: String,
        subtitle: String,
        biometricOnly: Boolean,
        onSuccess: () -> Unit,
        onUsePassword: () -> Unit = {},
        onError: (Int, String) -> Unit
    ) {
        if (biometricOnly) {
            if (!canUseBiometric(this)) {
                onError(
                    BiometricPrompt.ERROR_NO_BIOMETRICS,
                    "No fingerprint or face unlock is set up on this phone."
                )
                return
            }
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .setConfirmationRequired(false)
                .setNegativeButtonText("Use App Password")
                .build()
            launchBiometricPrompt(promptInfo, onSuccess, onUsePassword, onError)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            val status = BiometricManager.from(this).canAuthenticate(authenticators)
            if (status != BiometricManager.BIOMETRIC_SUCCESS) {
                onError(
                    status,
                    "No phone lock found. Set a PIN, pattern, password, or biometric in Settings first."
                )
                return
            }
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(authenticators)
                .setConfirmationRequired(false)
                .build()
            launchBiometricPrompt(promptInfo, onSuccess, onUsePassword, onError)
        } else {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km == null || !km.isDeviceSecure) {
                onError(
                    BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL,
                    "No phone lock found. Set a PIN, pattern, password, or biometric in Settings first."
                )
                return
            }
            if (canUseBiometric(this)) {
                suppressNextAutoLock = true
                @Suppress("DEPRECATION")
                val promptInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setDeviceCredentialAllowed(true)
                    .setConfirmationRequired(false)
                    .build()
                launchBiometricPrompt(promptInfo, onSuccess, onUsePassword, onError)
            } else {
                @Suppress("DEPRECATION")
                val intent = km.createConfirmDeviceCredentialIntent(title, subtitle)
                if (intent != null) {
                    pendingDeviceAuthSuccess = onSuccess
                    pendingDeviceAuthError = { msg ->
                        onError(BiometricPrompt.ERROR_USER_CANCELED, msg)
                    }
                    suppressNextAutoLock = true
                    credentialFallbackLauncher.launch(intent)
                } else {
                    onError(
                        BiometricPrompt.ERROR_UNABLE_TO_PROCESS,
                        "Could not open your phone's lock verification screen."
                    )
                }
            }
        }
    }

    private fun launchBiometricPrompt(
        promptInfo: BiometricPrompt.PromptInfo,
        onSuccess: () -> Unit,
        onUsePassword: () -> Unit,
        onError: (Int, String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    suppressNextAutoLock = false
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    suppressNextAutoLock = false
                    when (errorCode) {
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON -> onUsePassword()
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED -> {
                            // User dismissed the prompt; remain on the biometric-first screen.
                        }
                        else -> onError(errorCode, errString.toString())
                    }
                }
            }
        )
        try {
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            suppressNextAutoLock = false
            onError(
                BiometricPrompt.ERROR_UNABLE_TO_PROCESS,
                e.message ?: "Unable to start authentication prompt."
            )
        }
    }
}

// ---------- Reusable App Logo (Adaptive Vector Layers) ----------

@Composable
fun AutoLockAppLogo(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    saturation: Float = 1f,
    contentDescription: String? = "AutoLock logo"
) {
    val colorFilter = remember(saturation) {
        if (saturation >= 0.99f) null
        else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) })
    }

    Box(
        modifier = modifier.clip(shape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = Modifier
                .fillMaxSize()
                .scale(1.5f)
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = Modifier
                .fillMaxSize()
                .scale(1.5f)
        )
    }
}

// ---------- Core Helpers ----------

private fun getAppVersionName(context: Context): String {
    return try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        info.versionName ?: "1.0"
    } catch (_: Exception) {
        "1.0"
    }
}

private fun canUseBiometric(context: Context): Boolean {
    return BiometricManager.from(context)
        .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
}

private fun canUseDeviceLock(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        BiometricManager.from(context).canAuthenticate(authenticators) ==
                BiometricManager.BIOMETRIC_SUCCESS
    } else {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        km?.isDeviceSecure == true
    }
}

private fun hashSecret(secret: String): Triple<String, String, String> {
    val salt = ByteArray(16)
    SecureRandom().nextBytes(salt)
    val algo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        "PBKDF2WithHmacSHA256"
    } else {
        "PBKDF2WithHmacSHA1"
    }
    val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
    val hash = SecretKeyFactory.getInstance(algo).generateSecret(spec).encoded
    spec.clearPassword()
    return Triple(
        algo,
        Base64.encodeToString(salt, Base64.NO_WRAP),
        Base64.encodeToString(hash, Base64.NO_WRAP)
    )
}

private fun verifyCustomSecret(prefs: SharedPreferences, input: String): Boolean {
    val algo = prefs.getString(KEY_CUSTOM_ALGO, null) ?: return false
    val saltB64 = prefs.getString(KEY_CUSTOM_SALT, null) ?: return false
    val hashB64 = prefs.getString(KEY_CUSTOM_HASH, null) ?: return false
    return try {
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expectedHash = Base64.decode(hashB64, Base64.NO_WRAP)
        val spec = PBEKeySpec(input.toCharArray(), salt, PBKDF2_ITERATIONS, expectedHash.size * 8)
        val actualHash = SecretKeyFactory.getInstance(algo).generateSecret(spec).encoded
        spec.clearPassword()
        MessageDigest.isEqual(actualHash, expectedHash)
    } catch (_: Exception) {
        false
    }
}

private fun saveCustomPasswordLock(
    prefs: SharedPreferences,
    algo: String,
    saltB64: String,
    hashB64: String,
    enableBio: Boolean
) {
    prefs.edit()
        .putString(KEY_APP_LOCK_MODE, AppLockMode.CUSTOM_PIN.prefValue)
        .putBoolean(KEY_ALLOW_BIO_WITH_CUSTOM, enableBio)
        .putString(KEY_CUSTOM_ALGO, algo)
        .putString(KEY_CUSTOM_SALT, saltB64)
        .putString(KEY_CUSTOM_HASH, hashB64)
        .apply()
}

private fun loadTrustedMacs(prefs: SharedPreferences): Set<String> {
    val saved = prefs.getStringSet(KEY_TRUSTED_MACS, null)
    if (saved != null) {
        return saved.map { it.uppercase() }.toSet()
    }
    val legacyMac = prefs.getString(KEY_LEGACY_TARGET_MAC, null)
    return if (!legacyMac.isNullOrBlank()) setOf(legacyMac.uppercase()) else emptySet()
}

private fun loadTrustedNames(prefs: SharedPreferences): Map<String, String> {
    val raw = prefs.getString(KEY_TRUSTED_NAMES, null)
    if (!raw.isNullOrBlank()) {
        return try {
            val json = JSONObject(raw)
            val result = mutableMapOf<String, String>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key.uppercase()] = json.optString(key, "Unknown Device")
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }
    val legacyMac = prefs.getString(KEY_LEGACY_TARGET_MAC, null)
    val legacyName = prefs.getString(KEY_LEGACY_TARGET_NAME, null)
    return if (!legacyMac.isNullOrBlank() && !legacyName.isNullOrBlank()) {
        mapOf(legacyMac.uppercase() to legacyName)
    } else {
        emptyMap()
    }
}

private fun saveTrustedDevices(
    prefs: SharedPreferences,
    macs: Set<String>,
    names: Map<String, String>
) {
    val json = JSONObject()
    macs.forEach { mac ->
        json.put(mac, names[mac] ?: "Unknown Device")
    }
    prefs.edit()
        .putStringSet(KEY_TRUSTED_MACS, HashSet(macs))
        .putString(KEY_TRUSTED_NAMES, json.toString())
        .remove(KEY_LEGACY_TARGET_MAC)
        .remove(KEY_LEGACY_TARGET_NAME)
        .apply()
}

private fun hasBluetoothConnectPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

private fun isDeviceAdminActive(context: Context): Boolean {
    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    val admin = ComponentName(context, DeviceAdminLockReceiver::class.java)
    return dpm.isAdminActive(admin)
}

@SuppressLint("MissingPermission")
private fun loadPairedAndConnectedDevices(
    context: Context,
    onResult: (List<BtDeviceItem>) -> Unit
) {
    if (!hasBluetoothConnectPermission(context)) {
        onResult(emptyList())
        return
    }

    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val adapter = manager?.adapter
    if (manager == null || adapter == null) {
        onResult(emptyList())
        return
    }

    val bonded: List<BluetoothDevice> = try {
        adapter.bondedDevices?.toList() ?: emptyList()
    } catch (_: SecurityException) {
        emptyList()
    }

    val connectedMacs = mutableSetOf<String>()

    try {
        manager.getConnectedDevices(BluetoothProfile.GATT).forEach { device ->
            try {
                connectedMacs.add(device.address.uppercase())
            } catch (_: SecurityException) {}
        }
    } catch (_: Exception) {}

    fun emitUpdatedList() {
        val list = bonded.mapNotNull { device ->
            try {
                val addr = device.address.uppercase()
                val name = device.name ?: "Unknown Device"
                BtDeviceItem(
                    name = name,
                    address = addr,
                    isConnected = connectedMacs.contains(addr)
                )
            } catch (_: SecurityException) {
                null
            }
        }.sortedWith(
            compareByDescending<BtDeviceItem> { it.isConnected }
                .thenBy { it.name.lowercase() }
        )
        onResult(list)
    }

    emitUpdatedList()

    val mainHandler = Handler(Looper.getMainLooper())
    val profiles = listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)
    for (profileType in profiles) {
        try {
            adapter.getProfileProxy(
                context,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                        val foundMacs = try {
                            proxy.connectedDevices.mapNotNull { dev ->
                                try { dev.address.uppercase() } catch (_: SecurityException) { null }
                            }
                        } catch (_: SecurityException) {
                            emptyList()
                        } finally {
                            adapter.closeProfileProxy(profile, proxy)
                        }

                        if (foundMacs.isNotEmpty()) {
                            mainHandler.post {
                                connectedMacs.addAll(foundMacs)
                                emitUpdatedList()
                            }
                        }
                    }

                    override fun onServiceDisconnected(profile: Int) {}
                },
                profileType
            )
        } catch (_: Exception) {}
    }
}

private fun formatShortDate(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Accepted on device"
    return try {
        val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        "Accepted ${formatter.format(Date(timestampMs))}"
    } catch (_: Exception) {
        "Accepted on device"
    }
}

// ---------- Reusable Frosted UI Primitives ----------

@Composable
private fun AmbientBackdrop(
    palette: GlassPalette,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
                )
            )
    ) {
        content()
    }
}

@Composable
private fun GlassCard(
    palette: GlassPalette,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color = palette.card,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickableMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        Modifier
    }
    Surface(
        modifier = modifier.then(clickableMod),
        shape = shape,
        color = containerColor,
        border = BorderStroke(0.75.dp, palette.rim),
        shadowElevation = if (palette.isDark) 0.dp else 1.dp
    ) {
        Column(content = content)
    }
}

@Composable
private fun GlassIconButton(
    palette: GlassPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Int = 42,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = palette.cardStrong,
        border = BorderStroke(0.75.dp, palette.rim),
        shadowElevation = if (palette.isDark) 0.dp else 1.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

// ---------- Main App Container (Home <-> Settings) ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutoLockApp(
    prefs: SharedPreferences,
    palette: GlassPalette,
    appLockMode: AppLockMode,
    allowBiometricWithCustom: Boolean,
    themeMode: AppThemeMode,
    showMacAddresses: Boolean,
    resumeTick: Int,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onShowMacChange: (Boolean) -> Unit,
    onPrepareExternalLaunch: () -> Unit,
    onLockAppNow: () -> Unit,
    onSwitchToDeviceLock: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onSaveCustomPassword: (algo: String, saltB64: String, hashB64: String, enableBio: Boolean) -> Unit,
    onToggleBiometricWithCustom: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val appVersionName = remember(context) { getAppVersionName(context) }

    var hasBtPermission by remember { mutableStateOf(hasBluetoothConnectPermission(context)) }
    var isAdminActive by remember { mutableStateOf(isDeviceAdminActive(context)) }
    var isLockEnabled by remember { mutableStateOf(prefs.getBoolean(KEY_LOCK_ENABLED, false)) }
    var trustedMacs by remember { mutableStateOf(loadTrustedMacs(prefs)) }
    var trustedNames by remember { mutableStateOf(loadTrustedNames(prefs)) }
    var devices by remember { mutableStateOf<List<BtDeviceItem>>(emptyList()) }
    var refreshSpinCount by remember { mutableIntStateOf(0) }

    var showSettingsScreen by remember { mutableStateOf(false) }
    var showDevicePicker by remember { mutableStateOf(false) }
    var showLockSettingsDialog by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf(false) }
    var showDisableAdminDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val refreshAll = {
        hasBtPermission = hasBluetoothConnectPermission(context)
        isAdminActive = isDeviceAdminActive(context)
        loadPairedAndConnectedDevices(context) { updatedList ->
            devices = updatedList
        }
    }

    fun updateTrustedList(newMacs: Set<String>, newNames: Map<String, String>) {
        trustedMacs = newMacs
        trustedNames = newNames
        saveTrustedDevices(prefs, newMacs, newNames)
        if (newMacs.isEmpty() && isLockEnabled) {
            isLockEnabled = false
            prefs.edit().putBoolean(KEY_LOCK_ENABLED, false).apply()
            Toast.makeText(
                context,
                "Auto-Lock paused — no trusted devices left",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun toggleTrustedDevice(item: BtDeviceItem) {
        val mac = item.address.uppercase()
        val updatedMacs = trustedMacs.toMutableSet()
        val updatedNames = trustedNames.toMutableMap()
        if (mac in updatedMacs) {
            updatedMacs.remove(mac)
            updatedNames.remove(mac)
        } else {
            updatedMacs.add(mac)
            updatedNames[mac] = item.name
        }
        updateTrustedList(updatedMacs.toSet(), updatedNames.toMap())
    }

    fun removeTrustedMac(mac: String) {
        val key = mac.uppercase()
        val updatedMacs = trustedMacs.toMutableSet().apply { remove(key) }
        val updatedNames = trustedNames.toMutableMap().apply { remove(key) }
        updateTrustedList(updatedMacs.toSet(), updatedNames.toMap())
    }

    fun handleToggleLock(checked: Boolean) {
        when {
            checked && !hasBtPermission -> {
                Toast.makeText(context, "Allow Bluetooth access first", Toast.LENGTH_SHORT).show()
            }
            checked && !isAdminActive -> {
                Toast.makeText(context, "Activate Device Admin first", Toast.LENGTH_SHORT).show()
            }
            checked && trustedMacs.isEmpty() -> {
                Toast.makeText(context, "Add a trusted device first", Toast.LENGTH_SHORT).show()
                showDevicePicker = true
            }
            else -> {
                isLockEnabled = checked
                prefs.edit().putBoolean(KEY_LOCK_ENABLED, checked).apply()
            }
        }
    }

    fun handleTestLock() {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(context, DeviceAdminLockReceiver::class.java)
        if (dpm.isAdminActive(admin)) {
            dpm.lockNow()
        } else {
            Toast.makeText(context, "Activate Device Admin first", Toast.LENGTH_SHORT).show()
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasBtPermission = granted
        if (granted) {
            refreshAll()
        } else {
            Toast.makeText(context, "Bluetooth permission is needed to list devices", Toast.LENGTH_SHORT).show()
        }
    }

    val adminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isAdminActive = isDeviceAdminActive(context)
    }

    val btSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshAll()
    }

    val requestBtPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            onPrepareExternalLaunch()
            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    val requestActivateAdmin = {
        val admin = ComponentName(context, DeviceAdminLockReceiver::class.java)
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Allows AutoLock to lock your screen when any trusted Bluetooth device disconnects."
            )
        }
        onPrepareExternalLaunch()
        adminLauncher.launch(intent)
    }

    val openBtSettings = {
        onPrepareExternalLaunch()
        btSettingsLauncher.launch(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    LaunchedEffect(resumeTick, hasBtPermission) {
        refreshAll()
    }

    BackHandler(enabled = showSettingsScreen) {
        showSettingsScreen = false
    }

    val devicesByMac = remember(devices) {
        devices.associateBy { it.address.uppercase() }
    }

    val trustedEntries = remember(trustedMacs, trustedNames, devicesByMac) {
        trustedMacs.map { mac ->
            val live = devicesByMac[mac]
            TrustedDeviceEntry(
                address = mac,
                name = live?.name ?: trustedNames[mac] ?: "Unknown Device",
                isConnected = live?.isConnected == true,
                isPaired = live != null
            )
        }.sortedWith(
            compareByDescending<TrustedDeviceEntry> { it.isConnected }
                .thenBy { it.name.lowercase() }
        )
    }

    val connectedTrustedCount = trustedEntries.count { it.isConnected }
    val isSetupComplete = hasBtPermission && isAdminActive
    val isArmed = isSetupComplete && isLockEnabled && trustedMacs.isNotEmpty()

    if (showLegalDialog) {
        LegalDocumentsDialog(
            acceptedAtMs = getLegalAcceptedAt(prefs),
            onDismiss = { showLegalDialog = false }
        )
    }

    if (showLockSettingsDialog) {
        AppLockSettingsDialog(
            currentMode = appLockMode,
            currentAllowBio = allowBiometricWithCustom,
            resumeTick = resumeTick,
            onDismiss = { showLockSettingsDialog = false },
            onSwitchToDeviceLock = {
                onSwitchToDeviceLock(
                    {
                        showLockSettingsDialog = false
                        Toast.makeText(context, "App lock set to Phone Lock / Biometric", Toast.LENGTH_SHORT).show()
                    },
                    { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
                )
            },
            onSaveCustomPassword = { algo, saltB64, hashB64, enableBio ->
                onSaveCustomPassword(algo, saltB64, hashB64, enableBio)
                showLockSettingsDialog = false
                Toast.makeText(context, "Custom app password updated", Toast.LENGTH_SHORT).show()
            },
            onToggleBiometricWithCustom = onToggleBiometricWithCustom
        )
    }

    if (showDisableAdminDialog) {
        AlertDialog(
            onDismissRequest = { showDisableAdminDialog = false },
            containerColor = palette.cardStrong,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Disable Device Admin?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "AutoLock will pause protection until you re-enable Device Admin. You can then uninstall the app normally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                        val admin = ComponentName(context, DeviceAdminLockReceiver::class.java)
                        dpm.removeActiveAdmin(admin)
                        isAdminActive = false
                        isLockEnabled = false
                        prefs.edit().putBoolean(KEY_LOCK_ENABLED, false).apply()
                        showDisableAdminDialog = false
                        Toast.makeText(
                            context,
                            "Device Admin disabled. You can now uninstall AutoLock.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text("Disable", color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisableAdminDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            containerColor = palette.cardStrong,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Clear Trusted Devices?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove all ${trustedEntries.size} devices from your Trusted List? Protection will pause until you add a device again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        updateTrustedList(emptySet(), emptyMap())
                        Toast.makeText(context, "Trusted list cleared", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Clear All", color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    if (showDevicePicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDevicePicker = false },
            sheetState = sheetState,
            containerColor = if (palette.isDark) Color(0xFF131A22) else Color(0xFFF7F9FC),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(palette.mutedIcon.copy(alpha = 0.4f))
                )
            }
        ) {
            PairedDevicesSheetContent(
                palette = palette,
                hasBtPermission = hasBtPermission,
                devices = devices,
                trustedMacs = trustedMacs,
                showMacAddresses = showMacAddresses,
                refreshSpinCount = refreshSpinCount,
                onRefresh = {
                    refreshSpinCount++
                    refreshAll()
                },
                onOpenBtSettings = openBtSettings,
                onRequestBtPermission = requestBtPermission,
                onToggleDevice = { toggleTrustedDevice(it) },
                onRequestClearAll = { showClearAllDialog = true },
                onDone = { showDevicePicker = false }
            )
        }
    }

    AmbientBackdrop(palette = palette) {
        Scaffold(
            containerColor = Color.Transparent
        ) { innerPadding ->
            AnimatedContent(
                targetState = showSettingsScreen,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                transitionSpec = {
                    if (targetState) {
                        (slideInHorizontally(tween(260)) { it / 5 } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(220)) { -it / 8 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(260)) { -it / 8 } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(220)) { it / 5 } + fadeOut(tween(180)))
                    }
                },
                label = "home_settings_nav"
            ) { inSettings ->
                if (!inSettings) {
                    HomeScreenView(
                        palette = palette,
                        isArmed = isArmed,
                        isSetupComplete = isSetupComplete,
                        isLockEnabled = isLockEnabled,
                        hasBtPermission = hasBtPermission,
                        isAdminActive = isAdminActive,
                        trustedEntries = trustedEntries,
                        connectedTrustedCount = connectedTrustedCount,
                        showMacAddresses = showMacAddresses,
                        refreshSpinCount = refreshSpinCount,
                        onLockAppNow = onLockAppNow,
                        onOpenSettings = { showSettingsScreen = true },
                        onToggleProtection = { handleToggleLock(it) },
                        onTestLock = { handleTestLock() },
                        onOpenDevicePicker = {
                            refreshAll()
                            showDevicePicker = true
                        },
                        onRefresh = {
                            refreshSpinCount++
                            refreshAll()
                        },
                        onRemoveTrusted = { removeTrustedMac(it) },
                        onRequestBtPermission = requestBtPermission,
                        onActivateAdmin = requestActivateAdmin
                    )
                } else {
                    SettingsScreenView(
                        palette = palette,
                        appVersionName = appVersionName,
                        appLockMode = appLockMode,
                        allowBiometricWithCustom = allowBiometricWithCustom,
                        hasBtPermission = hasBtPermission,
                        isAdminActive = isAdminActive,
                        themeMode = themeMode,
                        showMacAddresses = showMacAddresses,
                        acceptedAtMs = getLegalAcceptedAt(prefs),
                        onBack = { showSettingsScreen = false },
                        onOpenAppLockDialog = { showLockSettingsDialog = true },
                        onLockAppNow = {
                            showSettingsScreen = false
                            onLockAppNow()
                        },
                        onRequestBtPermission = requestBtPermission,
                        onActivateAdmin = requestActivateAdmin,
                        onRequestDisableAdmin = { showDisableAdminDialog = true },
                        onOpenBtSettings = openBtSettings,
                        onThemeModeChange = onThemeModeChange,
                        onShowMacChange = onShowMacChange,
                        onOpenLegalDocs = { showLegalDialog = true }
                    )
                }
            }
        }
    }
}

// ---------- Home Screen (Clean & Focused) ----------

@Composable
private fun HomeScreenView(
    palette: GlassPalette,
    isArmed: Boolean,
    isSetupComplete: Boolean,
    isLockEnabled: Boolean,
    hasBtPermission: Boolean,
    isAdminActive: Boolean,
    trustedEntries: List<TrustedDeviceEntry>,
    connectedTrustedCount: Int,
    showMacAddresses: Boolean,
    refreshSpinCount: Int,
    onLockAppNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleProtection: (Boolean) -> Unit,
    onTestLock: () -> Unit,
    onOpenDevicePicker: () -> Unit,
    onRefresh: () -> Unit,
    onRemoveTrusted: (String) -> Unit,
    onRequestBtPermission: () -> Unit,
    onActivateAdmin: () -> Unit
) {
    val accent by animateColorAsState(
        targetValue = when {
            isArmed -> palette.primary
            !isSetupComplete -> palette.warning
            else -> palette.mutedIcon
        },
        animationSpec = tween(320),
        label = "orb_accent"
    )

    val orbSoft by animateColorAsState(
        targetValue = when {
            isArmed -> palette.primarySoft
            !isSetupComplete -> palette.warningSoft
            else -> palette.pill.copy(alpha = 0.7f)
        },
        animationSpec = tween(320),
        label = "orb_soft"
    )

    val orbScale by animateFloatAsState(
        targetValue = if (isArmed) 1.0f else 0.96f,
        animationSpec = tween(260),
        label = "orb_scale"
    )

    val logoSaturation by animateFloatAsState(
        targetValue = when {
            isArmed -> 1f
            !isSetupComplete -> 0.25f
            else -> 0.1f
        },
        animationSpec = tween(320),
        label = "orb_logo_saturation"
    )

    val refreshRotation by animateFloatAsState(
        targetValue = refreshSpinCount * 360f,
        animationSpec = tween(420),
        label = "home_refresh_spin"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Symmetric Minimal Top Bar with App Logo
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    palette = palette,
                    onClick = onLockAppNow
                ) {
                    LockGlyph(
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AutoLockAppLogo(
                        modifier = Modifier.size(26.dp),
                        shape = RoundedCornerShape(8.dp)
                    )
                    Text(
                        text = "AutoLock",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        color = palette.textPrimary
                    )
                }

                GlassIconButton(
                    palette = palette,
                    onClick = onOpenSettings
                ) {
                    SettingsGearGlyph(
                        tint = palette.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // 2. Centered Shield Protection Orb Using Real App Logo
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .scale(orbScale),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = if (isArmed) 0.28f else 0.12f),
                                    accent.copy(alpha = 0.0f)
                                )
                            ),
                            radius = size.minDimension * 0.5f
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .clip(CircleShape)
                            .background(orbSoft)
                            .clickable { onToggleProtection(!isLockEnabled) },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(108.dp),
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(
                                width = if (!isSetupComplete) 2.dp else 1.25.dp,
                                color = when {
                                    isArmed -> palette.primary.copy(alpha = 0.55f)
                                    !isSetupComplete -> palette.warning.copy(alpha = 0.75f)
                                    else -> palette.mutedIcon.copy(alpha = 0.35f)
                                }
                            ),
                            shadowElevation = if (palette.isDark) 0.dp else 6.dp
                        ) {
                            AutoLockAppLogo(
                                modifier = Modifier.fillMaxSize(),
                                shape = CircleShape,
                                saturation = logoSaturation
                            )
                        }
                    }
                }

                Text(
                    text = when {
                        isArmed -> "Protected"
                        !isSetupComplete -> "Setup Needed"
                        trustedEntries.isEmpty() -> "No Device Selected"
                        else -> "Paused"
                    },
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = palette.textPrimary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = when {
                        isArmed -> "${trustedEntries.size} trusted • $connectedTrustedCount connected"
                        !isSetupComplete -> "Enable required permissions below"
                        trustedEntries.isEmpty() -> "Add a Bluetooth device to arm lock"
                        else -> "Tap the logo or toggle to arm"
                    },
                    fontSize = 14.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = CircleShape,
                    color = palette.cardStrong,
                    border = BorderStroke(0.75.dp, palette.rim),
                    shadowElevation = if (palette.isDark) 0.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isArmed) "Auto-Lock On" else "Auto-Lock Off",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isArmed) palette.primary else palette.textSecondary
                        )
                        Switch(
                            checked = isLockEnabled,
                            onCheckedChange = onToggleProtection,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onPrimary,
                                checkedTrackColor = palette.primary,
                                uncheckedThumbColor = palette.textSecondary,
                                uncheckedTrackColor = palette.pill,
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }

        // 3. Inline Setup Card (only visible while setup is incomplete)
        if (!isSetupComplete) {
            item {
                GlassCard(
                    palette = palette,
                    shape = RoundedCornerShape(24.dp),
                    containerColor = palette.cardStrong
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Finish Quick Setup",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )

                        if (!hasBtPermission) {
                            SetupInlineRow(
                                palette = palette,
                                title = "Bluetooth Access",
                                subtitle = "Detect disconnects from your accessories",
                                buttonText = "Allow",
                                onClick = onRequestBtPermission
                            )
                        }

                        if (!isAdminActive) {
                            SetupInlineRow(
                                palette = palette,
                                title = "Screen Lock Permission",
                                subtitle = "Activate Device Admin to lock phone",
                                buttonText = "Activate",
                                onClick = onActivateAdmin
                            )
                        }
                    }
                }
            }
        }

        // 4. Symmetric 2-Pill Quick Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onTestLock),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardStrong,
                    border = BorderStroke(0.75.dp, palette.rim),
                    shadowElevation = if (palette.isDark) 0.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LockGlyph(
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Test Lock",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenDevicePicker),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.primary,
                    shadowElevation = if (palette.isDark) 0.dp else 2.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlusGlyph(
                            tint = palette.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Device",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onPrimary
                        )
                    }
                }
            }
        }

        // 5. Trusted Devices Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 4.dp, end = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Trusted Devices",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    if (trustedEntries.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = palette.primarySoft
                        ) {
                            Text(
                                text = trustedEntries.size.toString(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                GlassIconButton(
                    palette = palette,
                    onClick = onRefresh,
                    sizeDp = 34
                ) {
                    RefreshGlyph(
                        tint = palette.textSecondary,
                        modifier = Modifier
                            .size(14.dp)
                            .rotate(refreshRotation)
                    )
                }
            }
        }

        // 6. Trusted Devices List
        if (trustedEntries.isEmpty()) {
            item {
                GlassCard(
                    palette = palette,
                    onClick = onOpenDevicePicker,
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.pill),
                            contentAlignment = Alignment.Center
                        ) {
                            BluetoothGlyph(
                                tint = palette.mutedIcon,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "No trusted devices yet",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Tap here or \"Add Device\" to pick your earbuds, watch, or speaker.",
                            fontSize = 13.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(trustedEntries, key = { it.address }) { entry ->
                TrustedHomeCard(
                    palette = palette,
                    entry = entry,
                    showMac = showMacAddresses,
                    onRemove = { onRemoveTrusted(entry.address) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SetupInlineRow(
    palette: GlassPalette,
    title: String,
    subtitle: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Button(
            onClick = onClick,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary
            )
        ) {
            Text(buttonText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TrustedHomeCard(
    palette: GlassPalette,
    entry: TrustedDeviceEntry,
    showMac: Boolean,
    onRemove: () -> Unit
) {
    GlassCard(
        palette = palette,
        shape = RoundedCornerShape(22.dp),
        containerColor = palette.cardStrong
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (entry.isConnected) palette.primarySoft else palette.pill
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BluetoothGlyph(
                        tint = if (entry.isConnected) palette.primary else palette.mutedIcon,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (entry.isConnected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(palette.primary)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        entry.isConnected -> "Connected"
                        entry.isPaired -> "Offline"
                        else -> "Not paired"
                    },
                    fontSize = 12.sp,
                    fontWeight = if (entry.isConnected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (entry.isConnected) palette.primary else palette.textSecondary
                )
                if (showMac) {
                    Text(
                        text = entry.address,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.mutedIcon,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                CloseGlyph(
                    tint = palette.mutedIcon,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

// ---------- Add / Manage Paired Devices Bottom Sheet ----------

@Composable
private fun PairedDevicesSheetContent(
    palette: GlassPalette,
    hasBtPermission: Boolean,
    devices: List<BtDeviceItem>,
    trustedMacs: Set<String>,
    showMacAddresses: Boolean,
    refreshSpinCount: Int,
    onRefresh: () -> Unit,
    onOpenBtSettings: () -> Unit,
    onRequestBtPermission: () -> Unit,
    onToggleDevice: (BtDeviceItem) -> Unit,
    onRequestClearAll: () -> Unit,
    onDone: () -> Unit
) {
    val refreshRotation by animateFloatAsState(
        targetValue = refreshSpinCount * 360f,
        animationSpec = tween(420),
        label = "sheet_refresh_spin"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Paired Devices",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = if (devices.isEmpty()) "Select accessories to trust"
                    else "${devices.count { it.isConnected }} connected • ${devices.size} paired",
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenBtSettings),
                    shape = CircleShape,
                    color = palette.pill
                ) {
                    Text(
                        text = "BT Settings",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                GlassIconButton(
                    palette = palette,
                    onClick = onRefresh,
                    sizeDp = 36
                ) {
                    RefreshGlyph(
                        tint = palette.textPrimary,
                        modifier = Modifier
                            .size(15.dp)
                            .rotate(refreshRotation)
                    )
                }
            }
        }

        when {
            !hasBtPermission -> {
                GlassCard(palette = palette, shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Bluetooth permission required",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Allow access to view and pick your paired Bluetooth devices.",
                            fontSize = 13.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onRequestBtPermission,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary
                            )
                        ) {
                            Text("Allow Bluetooth")
                        }
                    }
                }
            }

            devices.isEmpty() -> {
                GlassCard(palette = palette, shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No paired devices found",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Pair your accessory in BT Settings, then tap Refresh.",
                            fontSize = 13.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(devices, key = { it.address }) { item ->
                        val isTrusted = item.address.uppercase() in trustedMacs
                        val rowColor by animateColorAsState(
                            targetValue = if (isTrusted) palette.primarySoft else palette.cardStrong,
                            animationSpec = tween(200),
                            label = "picker_row_bg"
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onToggleDevice(item) },
                            shape = RoundedCornerShape(20.dp),
                            color = rowColor
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (item.isConnected) palette.primary.copy(alpha = 0.16f)
                                            else palette.pill
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BluetoothGlyph(
                                        tint = if (item.isConnected) palette.primary else palette.mutedIcon,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (item.isConnected) "Connected" else "Paired",
                                        fontSize = 12.sp,
                                        color = if (item.isConnected) palette.primary else palette.textSecondary
                                    )
                                    if (showMacAddresses) {
                                        Text(
                                            text = item.address,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.mutedIcon
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                if (isTrusted) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CheckBadgeGlyph(
                                            tint = palette.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(palette.pill)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (trustedMacs.isNotEmpty()) {
                TextButton(
                    onClick = onRequestClearAll,
                    modifier = Modifier.weight(0.45f)
                ) {
                    Text(
                        text = "Clear All (${trustedMacs.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.danger
                    )
                }
            }

            Button(
                onClick = onDone,
                modifier = Modifier.weight(if (trustedMacs.isNotEmpty()) 0.55f else 1f),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary
                )
            ) {
                Text("Done", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ---------- Settings Screen (With Brand Footer) ----------

@Composable
private fun SettingsScreenView(
    palette: GlassPalette,
    appVersionName: String,
    appLockMode: AppLockMode,
    allowBiometricWithCustom: Boolean,
    hasBtPermission: Boolean,
    isAdminActive: Boolean,
    themeMode: AppThemeMode,
    showMacAddresses: Boolean,
    acceptedAtMs: Long,
    onBack: () -> Unit,
    onOpenAppLockDialog: () -> Unit,
    onLockAppNow: () -> Unit,
    onRequestBtPermission: () -> Unit,
    onActivateAdmin: () -> Unit,
    onRequestDisableAdmin: () -> Unit,
    onOpenBtSettings: () -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onShowMacChange: (Boolean) -> Unit,
    onOpenLegalDocs: () -> Unit
) {
    val appLockSubtitle = when {
        appLockMode == AppLockMode.DEVICE -> "Phone Lock & Biometric"
        allowBiometricWithCustom -> "Auto Fingerprint / Face • Password Backup"
        else -> "Custom App PIN / Password"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Symmetric Settings Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                palette = palette,
                onClick = onBack
            ) {
                BackArrowGlyph(
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = "Settings",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                color = palette.textPrimary
            )

            Spacer(modifier = Modifier.size(42.dp))
        }

        // Security Group
        SettingsGroupHeader("SECURITY", palette)
        GlassCard(palette = palette, shape = RoundedCornerShape(24.dp), containerColor = palette.cardStrong) {
            SettingsActionRow(
                palette = palette,
                title = "App Lock Method",
                subtitle = appLockSubtitle,
                onClick = onOpenAppLockDialog
            )
            Spacer(modifier = Modifier.height(2.dp))
            SettingsActionRow(
                palette = palette,
                title = "Lock AutoLock Now",
                subtitle = "Require verification immediately",
                onClick = onLockAppNow
            )
        }

        // Permissions & System Group
        SettingsGroupHeader("PERMISSIONS & SYSTEM", palette)
        GlassCard(palette = palette, shape = RoundedCornerShape(24.dp), containerColor = palette.cardStrong) {
            SettingsStatusRow(
                palette = palette,
                title = "Bluetooth Access",
                subtitle = if (hasBtPermission) "Granted" else "Needed to monitor devices",
                isActive = hasBtPermission,
                actionLabel = "Allow",
                onAction = onRequestBtPermission
            )
            Spacer(modifier = Modifier.height(2.dp))
            SettingsStatusRow(
                palette = palette,
                title = "Device Admin",
                subtitle = if (isAdminActive) "Active (screen lock enabled)" else "Needed to lock your screen",
                isActive = isAdminActive,
                actionLabel = "Activate",
                onAction = onActivateAdmin
            )
            if (isAdminActive) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRequestDisableAdmin)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Disable Device Admin",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.danger
                        )
                        Text(
                            text = "Required before uninstalling the app",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                    ChevronRightGlyph(tint = palette.danger.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            SettingsActionRow(
                palette = palette,
                title = "Phone Bluetooth Settings",
                subtitle = "Pair new earbuds, watches, or speakers",
                onClick = onOpenBtSettings
            )
        }

        // Display & Preferences Group
        SettingsGroupHeader("DISPLAY", palette)
        GlassCard(palette = palette, shape = RoundedCornerShape(24.dp), containerColor = palette.cardStrong) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Appearance",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.pill
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppThemeMode.entries.forEach { option ->
                            val selected = option == themeMode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) {
                                            if (palette.isDark) Color(0xFF2B394A) else Color.White
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .clickable { onThemeModeChange(option) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.primary else palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Show MAC Addresses",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Display hardware ID under device names",
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
                Switch(
                    checked = showMacAddresses,
                    onCheckedChange = onShowMacChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onPrimary,
                        checkedTrackColor = palette.primary,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.pill,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        }

        // About & Legal Group
        SettingsGroupHeader("ABOUT & LEGAL", palette)
        GlassCard(palette = palette, shape = RoundedCornerShape(24.dp), containerColor = palette.cardStrong) {
            SettingsActionRow(
                palette = palette,
                title = "Terms, Privacy & User Agreement",
                subtitle = "v$LEGAL_VERSION • ${formatShortDate(acceptedAtMs)}",
                onClick = onOpenLegalDocs
            )
        }

        // Centered Brand Footer with App Logo
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                shadowElevation = if (palette.isDark) 0.dp else 3.dp
            ) {
                AutoLockAppLogo(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "AutoLock",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = "Version $appVersionName • Offline Bluetooth Auto-Lock",
                fontSize = 11.sp,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun SettingsGroupHeader(title: String, palette: GlassPalette) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = palette.textSecondary,
        modifier = Modifier.padding(start = 10.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsActionRow(
    palette: GlassPalette,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        ChevronRightGlyph(tint = palette.mutedIcon, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun SettingsStatusRow(
    palette: GlassPalette,
    title: String,
    subtitle: String,
    isActive: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (isActive) {
            Surface(shape = CircleShape, color = palette.primarySoft) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CheckBadgeGlyph(tint = palette.primary, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Active",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary
                    )
                }
            }
        } else {
            Button(
                onClick = onAction,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary
                )
            ) {
                Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ---------- App Lock Method Dialog ----------

@Composable
private fun AppLockSettingsDialog(
    currentMode: AppLockMode,
    currentAllowBio: Boolean,
    resumeTick: Int,
    onDismiss: () -> Unit,
    onSwitchToDeviceLock: () -> Unit,
    onSaveCustomPassword: (algo: String, saltB64: String, hashB64: String, enableBio: Boolean) -> Unit,
    onToggleBiometricWithCustom: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasDeviceLock = remember(resumeTick) { canUseDeviceLock(context) }
    val hasBiometric = remember(resumeTick) { canUseBiometric(context) }

    var editingCustom by remember { mutableStateOf(false) }
    var secret by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var enableBio by remember { mutableStateOf(currentAllowBio && hasBiometric) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(currentAllowBio, hasBiometric) {
        enableBio = currentAllowBio && hasBiometric
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AutoLockAppLogo(
                    modifier = Modifier.size(28.dp),
                    shape = RoundedCornerShape(8.dp)
                )
                Text(
                    text = "App Lock Method",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!editingCustom) {
                    Text(
                        text = "Verification stays active whenever you open AutoLock. Choose your preferred method:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (currentMode == AppLockMode.CUSTOM_PIN && hasBiometric) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Auto fingerprint / face unlock",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = currentAllowBio,
                                onCheckedChange = { onToggleBiometricWithCustom(it) }
                            )
                        }
                    }

                    if (hasDeviceLock) {
                        Button(
                            onClick = onSwitchToDeviceLock,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = if (currentMode == AppLockMode.DEVICE) {
                                    "Phone Lock / Biometric (Active)"
                                } else {
                                    "Use Phone Lock / Biometric"
                                }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            editingCustom = true
                            errorMsg = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = if (currentMode == AppLockMode.CUSTOM_PIN) {
                                "Change Custom PIN / Password"
                            } else {
                                "Use Custom PIN / Password"
                            }
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = secret,
                        onValueChange = {
                            secret = it
                            errorMsg = null
                        },
                        label = { Text("New PIN / Password (min 4)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = {
                            confirm = it
                            errorMsg = null
                        },
                        label = { Text("Confirm PIN / Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (hasBiometric) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-unlock with fingerprint / face", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = enableBio, onCheckedChange = { enableBio = it })
                        }
                    }
                    if (errorMsg != null) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (editingCustom) {
                Button(
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        when {
                            secret.length < 4 -> errorMsg = "Use at least 4 characters."
                            secret != confirm -> errorMsg = "Passwords do not match."
                            else -> {
                                isSaving = true
                                scope.launch {
                                    val (algo, saltB64, hashB64) = withContext(Dispatchers.Default) {
                                        hashSecret(secret)
                                    }
                                    isSaving = false
                                    onSaveCustomPassword(algo, saltB64, hashB64, enableBio && hasBiometric)
                                }
                            }
                        }
                    }
                ) {
                    Text(if (isSaving) "Saving..." else "Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

// ---------- First-Time Security Setup Screen ----------

@Composable
private fun FirstTimeSecuritySetupScreen(
    palette: GlassPalette,
    resumeTick: Int,
    onPrepareExternalLaunch: () -> Unit,
    onRequestDeviceLock: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onDeviceLockRegistered: () -> Unit,
    onCustomPasswordRegistered: (algo: String, saltB64: String, hashB64: String, enableBio: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val hasDeviceLock = remember(resumeTick) { canUseDeviceLock(context) }
    val hasBiometric = remember(resumeTick) { canUseBiometric(context) }

    var showCustomForm by remember { mutableStateOf(!hasDeviceLock) }
    var secret by remember { mutableStateOf("") }
    var confirmSecret by remember { mutableStateOf("") }
    var showSecretText by remember { mutableStateOf(false) }
    var enableBioWithCustom by remember(hasBiometric) { mutableStateOf(hasBiometric) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val securitySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {}

    fun submitCustomPassword() {
        when {
            secret.length < 4 -> {
                errorMessage = "Enter at least 4 characters (PIN or password)."
                return
            }
            secret != confirmSecret -> {
                errorMessage = "Passwords do not match. Re-enter both fields."
                return
            }
        }
        errorMessage = null
        isSaving = true
        scope.launch {
            val (algo, saltB64, hashB64) = withContext(Dispatchers.Default) {
                hashSecret(secret)
            }
            isSaving = false
            onCustomPasswordRegistered(algo, saltB64, hashB64, enableBioWithCustom && hasBiometric)
        }
    }

    AmbientBackdrop(palette = palette) {
        Scaffold(containerColor = Color.Transparent) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    shadowElevation = if (palette.isDark) 0.dp else 5.dp
                ) {
                    AutoLockAppLogo(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(22.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Protect AutoLock",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Choose how you'll unlock AutoLock whenever you open the app.",
                        fontSize = 14.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                GlassCard(
                    palette = palette,
                    shape = RoundedCornerShape(24.dp),
                    containerColor = palette.cardStrong
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Phone Lock & Biometric",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Surface(
                                shape = CircleShape,
                                color = palette.primarySoft
                            ) {
                                Text(
                                    text = "Recommended",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "Uses your phone's fingerprint, face unlock, PIN, pattern, or password.",
                            fontSize = 13.sp,
                            color = palette.textSecondary
                        )

                        if (hasDeviceLock) {
                            Button(
                                onClick = {
                                    errorMessage = null
                                    onRequestDeviceLock(
                                        { onDeviceLockRegistered() },
                                        { msg -> errorMessage = msg }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(vertical = 13.dp)
                            ) {
                                Text("Verify & Enable", fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Text(
                                text = "No screen lock is set on this phone yet.",
                                fontSize = 12.sp,
                                color = palette.warning
                            )
                            OutlinedButton(
                                onClick = {
                                    onPrepareExternalLaunch()
                                    securitySettingsLauncher.launch(Intent(Settings.ACTION_SECURITY_SETTINGS))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Open Phone Security Settings")
                            }
                        }
                    }
                }

                GlassCard(
                    palette = palette,
                    shape = RoundedCornerShape(24.dp),
                    containerColor = palette.cardStrong
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCustomForm = !showCustomForm },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Custom App PIN / Password",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Separate secret code only for AutoLock.",
                                    fontSize = 13.sp,
                                    color = palette.textSecondary
                                )
                            }
                            TextButton(onClick = { showCustomForm = !showCustomForm }) {
                                Text(if (showCustomForm) "Hide" else "Set Up")
                            }
                        }

                        if (showCustomForm) {
                            val visualTransformation = if (showSecretText) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            }

                            OutlinedTextField(
                                value = secret,
                                onValueChange = {
                                    secret = it
                                    errorMessage = null
                                },
                                label = { Text("Create PIN or Password (min 4)") },
                                singleLine = true,
                                visualTransformation = visualTransformation,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Next
                                ),
                                trailingIcon = {
                                    TextButton(onClick = { showSecretText = !showSecretText }) {
                                        Text(if (showSecretText) "Hide" else "Show", fontSize = 12.sp)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )

                            OutlinedTextField(
                                value = confirmSecret,
                                onValueChange = {
                                    confirmSecret = it
                                    errorMessage = null
                                },
                                label = { Text("Confirm PIN or Password") },
                                singleLine = true,
                                visualTransformation = visualTransformation,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitCustomPassword() }),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )

                            if (hasBiometric) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Auto-unlock with fingerprint / face",
                                        fontSize = 13.sp,
                                        color = palette.textPrimary
                                    )
                                    Switch(
                                        checked = enableBioWithCustom,
                                        onCheckedChange = { enableBioWithCustom = it }
                                    )
                                }
                            }

                            Button(
                                onClick = { submitCustomPassword() },
                                enabled = !isSaving,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(vertical = 13.dp)
                            ) {
                                Text(
                                    text = if (isSaving) "Saving..." else "Save & Open AutoLock",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Text(
                                text = "If forgotten, clearing app data resets the custom password.",
                                fontSize = 11.sp,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------- Unlock Gate Screen (Biometric-First, Password On Choice) ----------

@Composable
private fun AppLockScreen(
    palette: GlassPalette,
    mode: AppLockMode,
    allowBiometricWithCustom: Boolean,
    lockSessionId: Int,
    resumeTick: Int,
    isResumed: Boolean,
    hasWindowFocus: Boolean,
    shouldAutoPrompt: Boolean,
    onMarkPrompted: () -> Unit,
    onRequestAuth: (
        biometricOnly: Boolean,
        onSuccess: () -> Unit,
        onUsePassword: () -> Unit,
        onError: (Int, String) -> Unit
    ) -> Unit,
    onVerifyCustomPassword: (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val passwordFocusRequester = remember { FocusRequester() }

    val canBio = remember(resumeTick) { canUseBiometric(context) }
    val bioAvailable = mode == AppLockMode.DEVICE || (allowBiometricWithCustom && canBio)

    var showPasswordEntry by remember(lockSessionId) {
        mutableStateOf(mode == AppLockMode.CUSTOM_PIN && !bioAvailable)
    }
    var input by remember(lockSessionId) { mutableStateOf("") }
    var showText by remember(lockSessionId) { mutableStateOf(false) }
    var errorMessage by remember(lockSessionId) { mutableStateOf<String?>(null) }
    var isVerifying by remember(lockSessionId) { mutableStateOf(false) }

    LaunchedEffect(bioAvailable, mode) {
        if (mode == AppLockMode.CUSTOM_PIN && !bioAvailable) {
            showPasswordEntry = true
        }
    }

    LaunchedEffect(showPasswordEntry) {
        if (showPasswordEntry) {
            delay(120)
            try {
                passwordFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    fun openPasswordEntry() {
        errorMessage = null
        showPasswordEntry = true
    }

    fun triggerPrompt() {
        errorMessage = null
        val bioOnly = mode == AppLockMode.CUSTOM_PIN
        onRequestAuth(
            bioOnly,
            { onUnlocked() },
            { openPasswordEntry() },
            { errorCode, msg ->
                errorMessage = msg
                if (
                    mode == AppLockMode.CUSTOM_PIN &&
                    (errorCode == BiometricPrompt.ERROR_LOCKOUT ||
                            errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT ||
                            errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS)
                ) {
                    showPasswordEntry = true
                }
            }
        )
    }

    fun submitCustomUnlock() {
        if (input.isEmpty()) {
            errorMessage = "Enter your PIN or password."
            return
        }
        errorMessage = null
        isVerifying = true
        scope.launch {
            val ok = withContext(Dispatchers.Default) {
                onVerifyCustomPassword(input)
            }
            isVerifying = false
            if (ok) {
                input = ""
                onUnlocked()
            } else {
                input = ""
                errorMessage = "Incorrect PIN or password. Try again."
            }
        }
    }

    val currentShouldAutoPrompt by rememberUpdatedState(shouldAutoPrompt)
    val currentTriggerPrompt by rememberUpdatedState { triggerPrompt() }

    LaunchedEffect(lockSessionId, isResumed, hasWindowFocus, bioAvailable, showPasswordEntry) {
        if (
            isResumed &&
            hasWindowFocus &&
            currentShouldAutoPrompt &&
            bioAvailable &&
            !showPasswordEntry
        ) {
            delay(120)
            if (currentShouldAutoPrompt) {
                onMarkPrompted()
                currentTriggerPrompt()
            }
        }
    }

    AmbientBackdrop(palette = palette) {
        Scaffold(containerColor = Color.Transparent) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(144.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.primary.copy(alpha = 0.25f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.5f
                        )
                    }
                    Surface(
                        modifier = Modifier.size(86.dp),
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.25.dp, palette.primary.copy(alpha = 0.45f)),
                        shadowElevation = if (palette.isDark) 0.dp else 5.dp
                    ) {
                        AutoLockAppLogo(
                            modifier = Modifier.fillMaxSize(),
                            shape = CircleShape
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "AutoLock",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = when {
                        mode == AppLockMode.CUSTOM_PIN && showPasswordEntry ->
                            "Enter your app PIN or password to continue."
                        mode == AppLockMode.CUSTOM_PIN ->
                            "Use fingerprint or face to open AutoLock."
                        else ->
                            "Use fingerprint, face, or your phone lock."
                    },
                    fontSize = 14.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (mode == AppLockMode.CUSTOM_PIN && showPasswordEntry) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            errorMessage = null
                        },
                        label = { Text("PIN or Password") },
                        singleLine = true,
                        visualTransformation = if (showText) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitCustomUnlock() }),
                        trailingIcon = {
                            TextButton(onClick = { showText = !showText }) {
                                Text(if (showText) "Hide" else "Show", fontSize = 12.sp)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(passwordFocusRequester),
                        shape = RoundedCornerShape(16.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { submitCustomUnlock() },
                        enabled = !isVerifying,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Text(
                            text = if (isVerifying) "Checking..." else "Unlock",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (bioAvailable) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    input = ""
                                    showPasswordEntry = false
                                    triggerPrompt()
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = palette.cardStrong,
                            border = BorderStroke(0.75.dp, palette.rim)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Use Fingerprint / Face",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = { triggerPrompt() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Text(
                            text = if (mode == AppLockMode.CUSTOM_PIN) {
                                "Unlock with Fingerprint / Face"
                            } else {
                                "Unlock with Biometric / Phone Lock"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (mode == AppLockMode.CUSTOM_PIN) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { openPasswordEntry() },
                            shape = RoundedCornerShape(16.dp),
                            color = palette.cardStrong,
                            border = BorderStroke(0.75.dp, palette.rim)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Use App Password",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

// ---------- Minimal Vector Canvas Icons ----------

@Composable
private fun LockGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.26f, h * 0.12f),
            size = Size(w * 0.48f, h * 0.48f),
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.42f),
            size = Size(w * 0.68f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
    }
}

@Composable
private fun SettingsGearGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f

        for (i in 0 until 8) {
            val angle = (i * 45.0) * (PI / 180.0)
            val startR = s * 0.31f
            val endR = s * 0.42f
            drawLine(
                color = tint,
                start = Offset(
                    cx + (cos(angle) * startR).toFloat(),
                    cy + (sin(angle) * startR).toFloat()
                ),
                end = Offset(
                    cx + (cos(angle) * endR).toFloat(),
                    cy + (sin(angle) * endR).toFloat()
                ),
                strokeWidth = s * 0.11f,
                cap = StrokeCap.Round
            )
        }

        drawCircle(
            color = tint,
            radius = s * 0.25f,
            center = Offset(cx, cy),
            style = Stroke(width = s * 0.105f)
        )
    }
}

@Composable
private fun PlusGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.15f
        val pad = size.minDimension * 0.12f
        drawLine(
            color = tint,
            start = Offset(size.width / 2f, pad),
            end = Offset(size.width / 2f, size.height - pad),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(pad, size.height / 2f),
            end = Offset(size.width - pad, size.height / 2f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun BackArrowGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.62f, h * 0.18f)
            lineTo(w * 0.28f, h * 0.50f)
            lineTo(w * 0.62f, h * 0.82f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun ChevronRightGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.34f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.34f, h * 0.84f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = w * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun BluetoothGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.30f)
            lineTo(w * 0.74f, h * 0.70f)
            lineTo(w * 0.50f, h * 0.90f)
            lineTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.74f, h * 0.30f)
            lineTo(w * 0.28f, h * 0.70f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = w * 0.10f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun RefreshGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawArc(
            color = tint,
            startAngle = 35f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.12f),
            size = Size(w * 0.76f, h * 0.76f),
            style = Stroke(width = w * 0.12f, cap = StrokeCap.Round)
        )
        val arrow = Path().apply {
            moveTo(w * 0.72f, h * 0.14f)
            lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.66f, h * 0.36f)
            close()
        }
        drawPath(path = arrow, color = tint)
    }
}

@Composable
private fun CheckBadgeGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val check = Path().apply {
            moveTo(w * 0.20f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.74f)
            lineTo(w * 0.82f, h * 0.28f)
        }
        drawPath(
            path = check,
            color = tint,
            style = Stroke(
                width = w * 0.14f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun CloseGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val pad = size.minDimension * 0.20f
        drawLine(
            color = tint,
            start = Offset(pad, pad),
            end = Offset(size.width - pad, size.height - pad),
            strokeWidth = size.minDimension * 0.14f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(size.width - pad, pad),
            end = Offset(pad, size.height - pad),
            strokeWidth = size.minDimension * 0.14f,
            cap = StrokeCap.Round
        )
    }
}