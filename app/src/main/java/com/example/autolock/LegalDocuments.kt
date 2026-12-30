package com.example.autolock

import android.content.SharedPreferences
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val LEGAL_VERSION = "1.0"
const val LEGAL_EFFECTIVE_DATE = "December 30, 2026"

private const val KEY_LEGAL_ACCEPTED = "legal_accepted"
private const val KEY_LEGAL_VERSION = "legal_accepted_version"
private const val KEY_LEGAL_ACCEPTED_AT = "legal_accepted_at"

private const val DEVELOPER_NAME = "Saurav"
private const val DEVELOPER_CONTACT = "https://github.com/Saurav1-0"
private const val JURISDICTION_CITY = "Katihar, Bihar, India"

fun hasAcceptedCurrentLegal(prefs: SharedPreferences): Boolean {
    return prefs.getBoolean(KEY_LEGAL_ACCEPTED, false) &&
            prefs.getString(KEY_LEGAL_VERSION, null) == LEGAL_VERSION
}

fun getLegalAcceptedAt(prefs: SharedPreferences): Long {
    return prefs.getLong(KEY_LEGAL_ACCEPTED_AT, 0L)
}

fun saveLegalAcceptance(prefs: SharedPreferences) {
    prefs.edit()
        .putBoolean(KEY_LEGAL_ACCEPTED, true)
        .putString(KEY_LEGAL_VERSION, LEGAL_VERSION)
        .putLong(KEY_LEGAL_ACCEPTED_AT, System.currentTimeMillis())
        .apply()
}

private fun formatAcceptedTimestamp(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Recorded on device"
    return try {
        val formatter = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
        formatter.format(Date(timestampMs))
    } catch (_: Exception) {
        "Recorded on device"
    }
}

enum class LegalDocTab(val shortLabel: String, val fullTitle: String) {
    TERMS("Terms", "Terms & Conditions"),
    PRIVACY("Privacy", "Privacy Policy"),
    USER_AGREEMENT("User Agmt", "User Agreement")
}

private data class LegalSection(
    val heading: String,
    val body: String
)

private val termsAndConditionsSections = listOf(
    LegalSection(
        "1. Acceptance of Terms",
        "These Terms & Conditions govern your download, installation, access, and use of the AutoLock Android application (\"App\"), package ID com.example.autolock, developed and provided by $DEVELOPER_NAME (\"Developer\"). By ticking the acceptance boxes and tapping \"Accept & Continue\", you enter into a binding agreement with the Developer. If you do not agree to any part of these terms, tap \"Decline & Exit\" and uninstall the App."
    ),
    LegalSection(
        "2. Limited License Grant",
        "Subject to your compliance with these Terms and the User Agreement, the Developer grants you a personal, limited, non-exclusive, non-transferable, revocable license to install and use the App solely on Android devices that you own or are explicitly authorized to manage. You obtain no ownership rights in the App, its source code, visual assets, icons, or branding."
    ),
    LegalSection(
        "3. How the App Works & Permissions",
        "AutoLock monitors Bluetooth disconnect broadcasts (ACTION_ACL_DISCONNECTED) for paired Bluetooth devices that you manually add to your Trusted List. When a trusted device disconnects while protection is armed, the App invokes Android's DevicePolicyManager.lockNow() command using the \"force-lock\" Device Administrator policy only. AutoLock also provides a mandatory in-app authentication gate using either Android's system biometric/screen-lock APIs or a locally hashed custom PIN/password."
    ),
    LegalSection(
        "4. No Guarantee of Locking or Anti-Theft Protection",
        "AutoLock is a convenience utility, NOT a certified security, anti-theft, or loss-prevention system. Android operating system updates, manufacturer (OEM) battery optimizations, Doze mode, background process limits, force-stopping the App, disabled permissions, Bluetooth hardware variations, wireless interference, or system bugs may delay, interrupt, or prevent the App from detecting a disconnect or locking your screen. You should not rely on AutoLock as your sole protection against theft, unauthorized access, or data loss."
    ),
    LegalSection(
        "5. Accidental Locks, Calls, & Safety Disclaimer",
        "Temporary Bluetooth signal drops, stepping out of range, battery depletion in an accessory, or switching audio outputs can trigger an immediate screen lock without warning. An unexpected lock may interrupt active tasks, unsaved work, navigation, phone calls, or emergency access. Do NOT configure or rely on AutoLock while driving, operating machinery, or in safety-critical, medical, or emergency situations."
    ),
    LegalSection(
        "6. Forced Credential Unlock After Locking",
        "Because AutoLock calls Android's DevicePolicyManager.lockNow(), your phone will typically require your primary PIN, pattern, or password (rather than fingerprint or face unlock) on the next unlock, depending on your Android version and manufacturer. You agree that the Developer is not liable for inconvenience, lockouts, or delayed access caused by this standard Android security behavior."
    ),
    LegalSection(
        "7. Device Administrator & Uninstallation",
        "Android restricts uninstallation of any application holding active Device Administrator status. To uninstall AutoLock, you must first open the App and tap \"Disable Device Admin\" in Settings (or disable AutoLock under Android Settings -> Security -> Device admin apps) before uninstalling it normally."
    ),
    LegalSection(
        "8. Forgotten Custom PIN / Password",
        "If you choose a Custom App PIN or Password instead of your phone's system lock, it is stored solely as a salted PBKDF2 cryptographic hash on your device. No recovery server, email reset, or developer backdoor exists. If you forget your custom PIN or password, you will have to clear AutoLock's app data (or disable Device Admin via Android Settings and reinstall), which resets your saved Trusted List and app settings."
    ),
    LegalSection(
        "9. Disclaimer of Warranties (\"AS IS\")",
        "TO THE MAXIMUM EXTENT PERMITTED BY APPLICABLE LAW, THE APP IS PROVIDED \"AS IS\" AND \"AS AVAILABLE\", WITH ALL FAULTS AND WITHOUT WARRANTIES OF ANY KIND, WHETHER EXPRESS, IMPLIED, OR STATUTORY, INCLUDING IMPLIED WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE, RELIABILITY, AVAILABILITY, ACCURACY, COMPATIBILITY, AND NON-INFRINGEMENT. THE DEVELOPER DOES NOT WARRANT THAT THE APP WILL BE ERROR-FREE, UNINTERRUPTED, OR COMPATIBLE WITH EVERY DEVICE OR ANDROID RELEASE."
    ),
    LegalSection(
        "10. Limitation of Liability",
        "TO THE MAXIMUM EXTENT PERMITTED BY APPLICABLE LAW, IN NO EVENT SHALL THE DEVELOPER BE LIABLE FOR ANY INDIRECT, INCIDENTAL, SPECIAL, CONSEQUENTIAL, EXEMPLARY, OR PUNITIVE DAMAGES, OR FOR ANY LOSS OF DATA, DEVICE THEFT, PROPERTY LOSS, UNAUTHORIZED DEVICE ACCESS, MISSED CALLS, BUSINESS INTERRUPTION, LOST PROFITS, OR PERSONAL INCONVENIENCE ARISING OUT OF OR RELATED TO YOUR USE OF OR INABILITY TO USE THE APP, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGES. WHERE LIABILITY CANNOT BE EXCLUDED, THE DEVELOPER'S TOTAL AGGREGATE LIABILITY FOR ALL CLAIMS COMBINED SHALL NOT EXCEED THE AMOUNT YOU ACTUALLY PAID TO THE DEVELOPER FOR THE APP IN THE TWELVE (12) MONTHS PRECEDING THE CLAIM (WHICH IS ₹0 FOR A FREE RELEASE)."
    ),
    LegalSection(
        "11. Indemnification",
        "You agree to defend, indemnify, and hold harmless the Developer from and against any claims, demands, damages, losses, liabilities, fines, and reasonable expenses (including legal fees) arising from: (a) your misuse of the App or violation of these Terms, the User Agreement, or applicable law; (b) installation or use of the App on any device without proper ownership or authorization; or (c) any dispute between you and a third party relating to your device or Bluetooth accessories."
    ),
    LegalSection(
        "12. Updates, Modifications & Discontinuation",
        "The Developer may update, modify, pause, or discontinue the App (or any feature) at any time without prior notice. These Terms may also be updated to reflect new features, legal changes, or security practices. Material updates will increment the document version and require your renewed acceptance before continued use of the App."
    ),
    LegalSection(
        "13. Intellectual Property & Third-Party Marks",
        "All original App code, UI layouts, and custom vector artwork belong to $DEVELOPER_NAME, except third-party libraries (such as AndroidX, Jetpack Compose, and Kotlin) governed by their respective open-source licenses. \"Android\" is a trademark of Google LLC and \"Bluetooth\" is a trademark of Bluetooth SIG, Inc. AutoLock is an independent utility and is not affiliated with, endorsed by, or sponsored by Google LLC or any phone or accessory manufacturer."
    ),
    LegalSection(
        "14. Governing Law & Jurisdiction",
        "These Terms, along with the Privacy Policy and User Agreement, are governed by the laws of India, including the Indian Contract Act, 1872 and the Information Technology Act, 2000 (without regard to conflict-of-law principles). Any dispute arising out of or relating to the App shall be subject to the exclusive jurisdiction of the competent courts located in $JURISDICTION_CITY, except where mandatory consumer-protection law in your jurisdiction requires otherwise."
    ),
    LegalSection(
        "15. Severability, Waiver, Force Majeure & Entire Agreement",
        "If any provision of these Terms is held invalid or unenforceable by a court, the remaining provisions continue in full force. Failure to enforce any right does not constitute a waiver. The Developer is not liable for delays or failures caused by events beyond reasonable control (including OS changes, hardware failures, or natural events). Together, these Terms, the Privacy Policy, and the User Agreement form the entire agreement between you and the Developer regarding AutoLock."
    ),
    LegalSection(
        "16. Contact",
        "For support inquiries, bug reports, or legal/grievance notices regarding AutoLock, reach the Developer ($DEVELOPER_NAME) through $DEVELOPER_CONTACT."
    )
)

private val privacyPolicySections = listOf(
    LegalSection(
        "1. Offline-First Privacy Overview",
        "AutoLock (com.example.autolock) is designed as an offline-only local utility. The current release does NOT declare or request the android.permission.INTERNET permission, does NOT operate developer-controlled servers, does NOT require account registration, and does NOT include third-party advertising, behavioral tracking, analytics, or crash-reporting SDKs."
    ),
    LegalSection(
        "2. Data Stored Strictly On Your Device",
        "All App preferences are stored locally in Android's app-private SharedPreferences file named \"bt_lock_prefs\". Depending on the features you enable, this file stores:\n• Trusted Bluetooth device names and hardware MAC addresses that you explicitly select.\n• Whether the Auto-Lock switch is enabled or paused.\n• Display preferences: selected appearance theme (System, Light, or Dark) and whether Bluetooth MAC addresses are shown.\n• Your selected App Lock mode (Phone Lock/Biometric or Custom App PIN/Password) and whether fingerprint/face unlock is allowed alongside a custom password.\n• If you set a Custom App PIN/Password: a random cryptographic salt, algorithm identifier, and salted PBKDF2 hash (65,536 iterations; HMAC-SHA256 on Android 8.0+ or HMAC-SHA1 on Android 7.0-7.1). Plaintext passwords are NOT stored.\n• Legal consent records: acceptance flag, accepted policy version, and acceptance timestamp."
    ),
    LegalSection(
        "3. Biometric & System Screen-Lock Data",
        "When you use Phone Lock / Biometric authentication, AutoLock delegates verification directly to Android's official BiometricPrompt, BiometricManager, and KeyguardManager APIs. AutoLock NEVER accesses, captures, processes, transmits, or stores your fingerprint images, facial scans, iris data, or phone lock PIN, pattern, or password. It only receives a success or error callback from the Android operating system."
    ),
    LegalSection(
        "4. Permissions Requested & Exact Purpose",
        "• Bluetooth (BLUETOOTH on Android 11 and lower; BLUETOOTH_CONNECT on Android 12+): Used strictly to list paired/connected Bluetooth devices and detect ACTION_ACL_DISCONNECTED broadcasts for devices you add to your Trusted List.\n• Device Administrator (BIND_DEVICE_ADMIN / force-lock policy only): Used strictly to call lockNow() when a trusted Bluetooth device disconnects or when you tap \"Test Lock\". The App does NOT request policies to wipe data, reset your device password, or monitor screen content.\n• Biometric (merged by androidx.biometric): Used strictly to display the system biometric verification prompt when you open AutoLock."
    ),
    LegalSection(
        "5. No Data Sharing, Selling, or Advertising",
        "Because the Developer does not receive or collect your personal data on external servers, the Developer does NOT sell, rent, trade, disclose, or monetize any user data, Bluetooth device identifiers, or usage behavior to third parties, advertisers, or data brokers."
    ),
    LegalSection(
        "6. Android Operating System Backups",
        "Your phone's operating system controls device-level backup features (such as Google Auto Backup) according to your Android backup settings and the App's manifest backup configuration. If device backup is enabled on your phone and permitted by the installed build, Android itself may back up local app preferences to your personal cloud account under your OS provider's own privacy policy. The Developer has no access to those backups."
    ),
    LegalSection(
        "7. Local Security Measures & Limitations",
        "AutoLock applies practical on-device protections, including app-private storage, salted PBKDF2 password hashing, and disabling recent-apps preview screenshots on Android 13+ (setRecentsScreenshotEnabled(false)). However, no software can guarantee absolute security on a rooted, jailbroken, malware-infected, or physically compromised device."
    ),
    LegalSection(
        "8. Data Retention & How to Delete Everything",
        "Your local preferences remain on your device only until you remove them. You can delete individual trusted devices or tap \"Clear All\" inside the App at any time. To erase all App data completely, tap \"Disable Device Admin\" in AutoLock Settings (or revoke it in Android Settings -> Security -> Device admin apps), then either clear the App's storage in Android App Info or uninstall AutoLock."
    ),
    LegalSection(
        "9. Children's Privacy",
        "AutoLock is not intended for independent use by individuals under 18 years of age (or the applicable age of legal majority) without the supervision and consent of a parent or legal guardian. The Developer does not knowingly collect personal information from children."
    ),
    LegalSection(
        "10. Changes to This Privacy Policy",
        "If future versions of AutoLock introduce new permissions, backup behavior, cloud features, analytics, or online services, this Privacy Policy will be updated, the version number will be incremented, and you will be prompted to review and accept the revised policy before continuing to use those updates."
    ),
    LegalSection(
        "11. Privacy & Grievance Contact",
        "For privacy questions, disclosures, or grievance requests under applicable Indian data protection laws (including the Information Technology Act, 2000 and applicable provisions of the Digital Personal Data Protection Act, 2023 as enacted and notified), contact the Developer ($DEVELOPER_NAME) via $DEVELOPER_CONTACT."
    )
)

private val userAgreementSections = listOf(
    LegalSection(
        "1. Eligibility & Device Ownership",
        "By using AutoLock, you confirm that you are at least 18 years old (or using the App with the consent of a parent or legal guardian) and have the legal capacity to enter into this User Agreement. You agree to install and activate AutoLock ONLY on devices that you personally own or have explicit, verifiable authorization to administer."
    ),
    LegalSection(
        "2. Prohibited Uses",
        "You strictly agree NOT to use AutoLock to:\n• Lock, interfere with, monitor, harass, coerce, or restrict access to any other person's device without their explicit consent.\n• Operate the App as stalkerware, prankware, ransomware, or malicious device-locking software.\n• Reverse engineer, decompile, disassemble, tamper with, or attempt to bypass the App's security or licensing controls except to the extent permitted by applicable law.\n• Repackage, resell, or redistribute modified copies of the App claiming to be the original Developer.\n• Use the App in any manner that violates Indian law or any other law applicable where you use the App."
    ),
    LegalSection(
        "3. Your Operational Responsibilities",
        "You are responsible for:\n• Configuring your phone's lock screen (PIN, pattern, password, or biometric) before relying on AutoLock.\n• Verifying which Bluetooth devices are included in your Trusted List and testing disconnect behavior in a safe environment before daily use.\n• Keeping track of your Custom App PIN or Password (if enabled), as no remote reset is available.\n• Managing Android battery-optimization settings on your device if you want more reliable background receiver delivery.\n• Ensuring AutoLock is paused before lending your device, updating accessories, driving, or handling urgent communications.\n• Disabling Device Administrator permission prior to uninstalling the App."
    ),
    LegalSection(
        "4. Informed Assumption of Risk",
        "You expressly understand and accept the operational trade-offs of Bluetooth-triggered device locking: (a) brief wireless drops or battery shutdowns may lock your phone unexpectedly; (b) Android background limits, OS updates, or Bluetooth stack failures may prevent a lock from occurring when you expect one; (c) DevicePolicyManager.lockNow() may force PIN/pattern/password entry on unlock; and (d) AutoLock cannot recover a lost or stolen device or prevent physical hardware tampering."
    ),
    LegalSection(
        "5. Electronic Record & Binding Consent",
        "By checking all three acceptance boxes and pressing \"Accept & Continue\", you agree that your electronic action constitutes valid, binding clickwrap consent and creates an electronic record equivalent to a written signature under the Information Technology Act, 2000 and other applicable laws. The App stores the accepted version and timestamp locally on your device as confirmation."
    ),
    LegalSection(
        "6. No Legal, Security, or Professional Advice",
        "Nothing inside AutoLock or its documentation constitutes professional cybersecurity certification, legal advice, or a guarantee of regulatory compliance for workplace, enterprise, or high-security environments."
    ),
    LegalSection(
        "7. Termination of License & Survival",
        "Your right to use AutoLock terminates automatically if you breach this User Agreement or the Terms & Conditions. Upon termination, you must disable Device Administrator access, cease using the App, and uninstall it from your device. Provisions regarding warranty disclaimers, limitation of liability, indemnification, intellectual property, assumption of risk, and governing law survive termination or uninstallation."
    ),
    LegalSection(
        "8. Contact & Notices",
        "Questions or notices regarding this User Agreement should be directed to $DEVELOPER_NAME at $DEVELOPER_CONTACT. Governing law and jurisdiction follow Section 14 of the Terms & Conditions (laws of India; courts at $JURISDICTION_CITY)."
    )
)

private fun sectionsForTab(tab: LegalDocTab): List<LegalSection> {
    return when (tab) {
        LegalDocTab.TERMS -> termsAndConditionsSections
        LegalDocTab.PRIVACY -> privacyPolicySections
        LegalDocTab.USER_AGREEMENT -> userAgreementSections
    }
}

@Composable
fun LegalAcceptanceScreen(
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(LegalDocTab.TERMS) }
    var acceptedTerms by remember { mutableStateOf(false) }
    var acceptedPrivacy by remember { mutableStateOf(false) }
    var acceptedUserAgmt by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    LaunchedEffect(selectedTab) {
        scrollState.scrollTo(0)
    }

    val allChecked = acceptedTerms && acceptedPrivacy && acceptedUserAgmt

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with App Logo
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AutoLockAppLogo(
                    modifier = Modifier.size(58.dp),
                    shape = RoundedCornerShape(16.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Version $LEGAL_VERSION • Effective $LEGAL_EFFECTIVE_DATE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Legal Terms & Privacy",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Please review and accept all three documents to continue using AutoLock.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Segmented Tab Selector
            LegalTabBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )

            // Scrollable Legal Document Body
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = selectedTab.fullTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = "AutoLock (com.example.autolock) • Developer: $DEVELOPER_NAME • Effective: $LEGAL_EFFECTIVE_DATE",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )

                    sectionsForTab(selectedTab).forEach { section ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = section.heading,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                lineHeight = 18.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Explicit Clickwrap Checkboxes
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    1.dp,
                    if (allChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    LegalCheckRow(
                        checked = acceptedTerms,
                        label = "I have read and agree to the Terms & Conditions",
                        onCheckedChange = { acceptedTerms = it },
                        onReadClick = { selectedTab = LegalDocTab.TERMS }
                    )
                    LegalCheckRow(
                        checked = acceptedPrivacy,
                        label = "I have read and agree to the Privacy Policy",
                        onCheckedChange = { acceptedPrivacy = it },
                        onReadClick = { selectedTab = LegalDocTab.PRIVACY }
                    )
                    LegalCheckRow(
                        checked = acceptedUserAgmt,
                        label = "I have read and agree to the User Agreement",
                        onCheckedChange = { acceptedUserAgmt = it },
                        onReadClick = { selectedTab = LegalDocTab.USER_AGREEMENT }
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier.weight(0.42f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Text("Decline & Exit", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onAccept,
                    enabled = allChecked,
                    modifier = Modifier.weight(0.58f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Text("Accept & Continue", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun LegalTabBar(
    selectedTab: LegalDocTab,
    onSelectTab: (LegalDocTab) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LegalDocTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surface
                            else Color.Transparent
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.shortLabel,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun LegalCheckRow(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit,
    onReadClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
            lineHeight = 16.sp
        )
        Text(
            text = "Read",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { onReadClick() }
                .padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun LegalInfoCard(
    acceptedVersion: String,
    acceptedAtMs: Long,
    onViewDocuments: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AutoLockAppLogo(
                modifier = Modifier.size(32.dp),
                shape = RoundedCornerShape(9.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Legal & Privacy (v$acceptedVersion)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Accepted ${formatAcceptedTimestamp(acceptedAtMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(
                onClick = onViewDocuments,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("View Docs", fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun LegalDocumentsDialog(
    initialTab: LegalDocTab = LegalDocTab.TERMS,
    acceptedAtMs: Long,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(initialTab) }
    val scrollState = rememberScrollState()
    LaunchedEffect(selectedTab) {
        scrollState.scrollTo(0)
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
                    modifier = Modifier.size(30.dp),
                    shape = RoundedCornerShape(9.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = selectedTab.fullTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "v$LEGAL_VERSION • Accepted ${formatAcceptedTimestamp(acceptedAtMs)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LegalTabBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 380.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    sectionsForTab(selectedTab).forEach { section ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = section.heading,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}