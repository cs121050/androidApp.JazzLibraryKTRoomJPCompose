package com.example.jazzlibraryktroomjpcompose.ui.leftdrawer

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.jazzlibraryktroomjpcompose.domain.models.AuthState
import com.example.jazzlibraryktroomjpcompose.domain.models.User
import com.example.jazzlibraryktroomjpcompose.ui.auth.AuthViewModel
import com.example.jazzlibraryktroomjpcompose.ui.update.UpdateManager
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.jazzlibraryktroomjpcompose.ui.audio.GlobalAudioEffectsController
import com.example.jazzlibraryktroomjpcompose.ui.audio.GlobalAudioEffectStatus
import kotlin.math.roundToInt

private enum class ContactOption { GENERAL, FEATURE, BUG }

@Composable
fun LeftDrawer(
    isOpen: Boolean,
    onClose: () -> Unit,
    onRefreshClick: () -> Unit,
    onClearHistoryClick: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier,
    onAboutClick: () -> Unit,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val authState by authViewModel.authState.collectAsState()
    val currentUser = (authState as? AuthState.Authenticated)?.user
    val updateManager = remember { UpdateManager(context) }
    val versionName = remember {
        try {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName ?: "Unknown"
        } catch (_: Exception) { "Unknown" }
    }
    val deviceInfo = remember {
        "Android SDK ${Build.VERSION.SDK_INT} — ${Build.MANUFACTURER} ${Build.MODEL}"
    }

    var showContactDialog by remember { mutableStateOf(false) }

    // Square drawer — no border, no rounded corners.
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* consume taps so the scrim behind is not triggered */ }
            .padding(16.dp)
    ) {
        UserProfileHeader(currentUser)

        Spacer(Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item {
                DrawerRow(
                    title = if (currentUser == null) "Login / Sign Up" else "Sign Out",
                    icon = if (currentUser == null) Icons.Default.Login else Icons.Default.Logout,
                    onClick = {
                        if (currentUser != null) {
                            authViewModel.signOut()
                            onClose()
                        } else {
                            // Navigate away → keep drawer OPEN so Back returns to it.
                            onLoginClick()
                        }
                    }
                )
            }

            // --- Main title: Settings (primary colour) ---
            item { DrawerSectionTitle("Settings") }

            // --- Sub-section: Support ---
            item { DrawerSubHeader("Support") }
            item {
                DrawerRow(
                    title = "Contact us",
                    icon = Icons.Default.Email,
                    onClick = { showContactDialog = true }   // ← opens modal, drawer stays for now
                )
            }

            // --- Sub-section: General Settings ---
            item { DrawerSubHeader("General Settings") }
            item {
                DrawerRow(
                    title = "Refresh data",
                    icon = Icons.Default.Refresh,
                    onClick = { onRefreshClick(); onClose() }
                )
            }
            item {
                DrawerRow(
                    title = "Clear history",
                    icon = Icons.Default.History,
                    onClick = { onClearHistoryClick(); onClose() }
                )
            }
            item { SoundBoostRow() }
            item {
                DrawerRow(
                    title = "Check for updates",
                    description = versionName,
                    icon = Icons.Default.SystemUpdate,
                    onClick = { updateManager.openDownloadUrl(); onClose() }
                )
            }

            // --- Sub-section: About ---
            item { DrawerSubHeader("About") }
            item {
                DrawerRow(
                    title = "Instagram",
                    description = "@sarado.nicos",
                    icon = Icons.Default.CameraAlt,
                    onClick = {
                        openExternalUrl(context, "https://www.instagram.com/sarado.nicos/")
                        onClose()
                    }
                )
            }
            item {
                DrawerRow(
                    title = "Website",
                    description = "https://jazzliangularpage-production.up.railway.app/download",
                    icon = Icons.Default.Language,
                    onClick = {
                        openExternalUrl(
                            context,
                            "https://jazzliangularpage-production.up.railway.app/download"
                        )
                        onClose()
                    }
                )
            }
            item {
                DrawerRow(
                    title = "Facebook",
                    description = "https://www.facebook.com/nikos.saradopoulos",
                    icon = Icons.Default.People,
                    onClick = {
                        openExternalUrl(
                            context,
                            "https://www.facebook.com/nikos.saradopoulos"
                        )
                        onClose()
                    }
                )
            }
            item {
                DrawerRow(
                    title = "Support us in Ko-fi",
                    description = "https://ko-fi.com/nickossarado",
                    icon = Icons.Default.Favorite,
                    onClick = {
                        openExternalUrl(context, "https://ko-fi.com/nickossarado")
                        onClose()
                    }
                )
            }
            item {
                DrawerRow(
                    title = "Our vision",
                    icon = Icons.Default.Visibility,
                    onClick = { onAboutClick() }   // keep drawer OPEN behind About screen
                )
            }
        }
    }

    if (showContactDialog) {
        ContactUsDialog(
            onDismiss = { showContactDialog = false },
            onOptionSelected = { option ->
                showContactDialog = false
                sendContactEmail(context, option, versionName, deviceInfo)
                onClose()
            }
        )
    }
}

/* ---------- Contact Us modal ---------- */

@Composable
private fun ContactUsDialog(
    onDismiss: () -> Unit,
    onOptionSelected: (ContactOption) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Contact Us",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Spacer(Modifier.height(8.dp))
                DrawerRow(
                    title = "General Question",
                    icon = Icons.Default.Email,
                    onClick = { onOptionSelected(ContactOption.GENERAL) }
                )
                DrawerRow(
                    title = "Feature Request",
                    icon = Icons.Default.Lightbulb,
                    onClick = { onOptionSelected(ContactOption.FEATURE) }
                )
                DrawerRow(
                    title = "Bug Report",
                    icon = Icons.Default.BugReport,
                    onClick = { onOptionSelected(ContactOption.BUG) }
                )
            }
        }
    }
}

/* ---------- Header composables ---------- */

/** Big primary-coloured title, divider underneath — unmistakably the page title. */
@Composable
private fun DrawerSectionTitle(title: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 4.dp)
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
    }
}

/** Sub-section label (primary, semibold) — visually a tier below the title. */
@Composable
private fun DrawerSubHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 2.dp, start = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
}

/* ---------- Item row ---------- */

@Composable
private fun DrawerRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    description: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/* ---------- Sound boost (intentionally disabled) ---------- */

@Composable
private fun SoundBoostRow() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("sound_boost_settings", Context.MODE_PRIVATE)
    }

    var enabled by rememberSaveable {
        mutableStateOf(preferences.getBoolean("enabled", false))
    }
    var expanded by rememberSaveable {
        mutableStateOf(preferences.getBoolean("bands_expanded", false))
    }
    var boost by rememberSaveable {
        mutableFloatStateOf(preferences.getFloat("boost", 50f).coerceIn(50f, 100f))
    }
    var bass by rememberSaveable {
        mutableFloatStateOf(preferences.getFloat("bass", 50f).coerceIn(50f, 100f))
    }
    var mid by rememberSaveable {
        mutableFloatStateOf(preferences.getFloat("mid", 50f).coerceIn(50f, 100f))
    }
    var treble by rememberSaveable {
        mutableFloatStateOf(preferences.getFloat("treble", 50f).coerceIn(50f, 100f))
    }

    val effectStatus by GlobalAudioEffectsController.status.collectAsState()

    fun saveSettings() {
        preferences.edit()
            .putBoolean("enabled", enabled)
            .putBoolean("bands_expanded", expanded)
            .putFloat("boost", boost)
            .putFloat("bass", bass)
            .putFloat("mid", mid)
            .putFloat("treble", treble)
            .apply()
    }

    LaunchedEffect(enabled) {
        if (enabled) {
            if (!GlobalAudioEffectsController.enable()) {
                enabled = false
                saveSettings()
            } else {
                GlobalAudioEffectsController.setMasterPercent(boost)
                GlobalAudioEffectsController.setBassPercent(bass)
                GlobalAudioEffectsController.setMidPercent(mid)
                GlobalAudioEffectsController.setTreblePercent(treble)
            }
        } else {
            GlobalAudioEffectsController.disable()
        }
    }



    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.VolumeUp,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.width(16.dp))

            Text(
                text = "Sound boost",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Switch(
                checked = enabled,
                onCheckedChange = { checked ->
                    enabled = checked
                    saveSettings()
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 40.dp,
                    end =  0.dp,
                    top = 2.dp
                )
        ) {

        val effectStatus by GlobalAudioEffectsController.status.collectAsState()


        Text(
            text = "Warning: Global audio effects may affect other apps and can cause distortion.",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (effectStatus == GlobalAudioEffectStatus.UNSUPPORTED) {
            Text(
                text = "Audio effects are unsupported on this device.",
                modifier = Modifier.padding(start = 40.dp, top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }


        // The boost slider stays visible while off, but is disabled.
        SoundBoostBar(
            label = "Boost",
            value = boost,
            enabled = enabled,
            outputPercent = (boost * 2f).roundToInt(),
            compact = false,
            onValueChange = { newValue ->
                boost = newValue.coerceIn(50f, 100f)

                // Master boost also raises all three EQ bands together.
                val linkedBandValue = boost
                bass = linkedBandValue
                mid = linkedBandValue
                treble = linkedBandValue

                if (enabled) {
                    GlobalAudioEffectsController.setMasterPercent(boost)
                    GlobalAudioEffectsController.setBassPercent(bass)
                    GlobalAudioEffectsController.setMidPercent(mid)
                    GlobalAudioEffectsController.setTreblePercent(treble)
                }
                saveSettings()
            }
        )
//
//        IconButton(
//            onClick = {
//                expanded = !expanded
//                saveSettings()
//            },
//            modifier = Modifier
//                .align(Alignment.CenterHorizontally)
//                .size(36.dp)
//        ) {
//            Icon(
//                imageVector = if (expanded) {
//                    Icons.Default.ExpandLess
//                } else {
//                    Icons.Default.ExpandMore
//                },
//                contentDescription = if (expanded) {
//                    "Hide equalizer bands"
//                } else {
//                    "Show equalizer bands"
//                }
//            )
//        }
//
//        if (expanded) {
//            SoundBoostBar(
//                label = "Bass",
//                value = bass,
//                enabled = enabled,
//                outputPercent = null,
//                compact = true,
//                onValueChange = { value ->
//                    bass = value.coerceIn(50f, 100f)
//                    if (enabled) {
//                        GlobalAudioEffectsController.setBassPercent(bass)
//                    }
//                    saveSettings()
//                }
//            )
//
//            SoundBoostBar(
//                label = "Mid",
//                value = mid,
//                enabled = enabled,
//                outputPercent = null,
//                compact = true,
//                onValueChange = { value ->
//                    mid = value.coerceIn(50f, 100f)
//                    if (enabled) {
//                        GlobalAudioEffectsController.setMidPercent(mid)
//                    }
//                    saveSettings()
//                }
//            )
//
//            SoundBoostBar(
//                label = "Treble",
//                value = treble,
//                enabled = enabled,
//                outputPercent = null,
//                compact = true,
//                onValueChange = { value ->
//                    treble = value.coerceIn(50f, 100f)
//                    if (enabled) {
//                        GlobalAudioEffectsController.setTreblePercent(treble)
//                    }
//                    saveSettings()
//                }
//            )
//        }
      }

    }
}

@Composable
private fun SoundBoostBar(
    label: String,
    value: Float,
    enabled: Boolean,
    outputPercent: Int?,
    compact: Boolean,
    onValueChange: (Float) -> Unit
) {


        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            contentAlignment = Alignment.Center
        ) {


            Slider(
                value = value,
                onValueChange = { changed ->
                    onValueChange(changed.coerceIn(50f, 100f))
                },
                enabled = enabled,
                valueRange = 50f..100f,
                steps = 0,
                modifier = Modifier.fillMaxWidth()
            )

            // Put the name inside the left/neutral half of the slider track,
            // not above the bar.
            Text(
                text = label,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.background
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                }
            )
        }

//        Text(
//            text = if (outputPercent == null) {
//                "${value.roundToInt()}% EQ"
//            } else {
//                "${value.roundToInt()}% boost control · $outputPercent% nominal output"
//            },
//            modifier = Modifier.padding(start = 10.dp),
//            style = MaterialTheme.typography.labelSmall,
//            color = MaterialTheme.colorScheme.onSurfaceVariant
//        )

}

/* ---------- Profile header ---------- */

@Composable
private fun UserProfileHeader(currentUser: User?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.BottomStart
        ) {
            if (currentUser?.photoUrl != null) {
                AsyncImage(
                    model = currentUser.photoUrl,
                    contentDescription = "Profile photo",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column {
            if (currentUser != null) {
                Text(
                    text = currentUser.displayName ?: currentUser.email ?: "User",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (currentUser.isAnonymous) {
                    Text(
                        text = "Anonymous",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "Not logged in",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/* ---------- Helpers ---------- */

private fun openExternalUrl(context: Context, url: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No app is available to open this link", Toast.LENGTH_SHORT).show()
    }
}

private fun sendContactEmail(
    context: Context,
    option: ContactOption,
    versionName: String,
    deviceInfo: String
) {
    val (subject, body) = when (option) {
        ContactOption.GENERAL -> "Jazzli Support Request" to
                """
            Dear Jazzli,                      
            
            {Write you message here}
            
            Jazzli version: $versionName
            Device: $deviceInfo
            """.trimIndent()

        ContactOption.FEATURE -> "Jazzli Feature Request" to
                """
            Dear Jazzli,        
            
            I’m reaching out to share an idea for a new feature:
                                
            Jazzli version: $versionName
            Device: $deviceInfo
            """.trimIndent()

        ContactOption.BUG -> "Jazzli Bug Report" to
                """
            Dear Jazzli,          
                    
            About this Bug:

            Steps to Reproduce:

            Expected Results:

            Actual Results:

            screenshots:

            Jazzli version: $versionName
            Device: $deviceInfo
            """.trimIndent()
    }

    val mailto = "mailto:sarrjazzlibrary@gmail.com" +
            "?subject=" + Uri.encode(subject) +
            "&body="    + Uri.encode(body)

    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(mailto)).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf("sarrjazzlibrary@gmail.com"))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Fallback: open Gmail in the browser composer.
        val web = "https://mail.google.com/mail/?view=cm&fs=1" +
                "&to="      + Uri.encode("sarrjazzlibrary@gmail.com") +
                "&su="      + Uri.encode(subject) +
                "&body="    + Uri.encode(body)
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(web))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}


@Composable
fun SoundBoostControl() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("sound_boost_settings", Context.MODE_PRIVATE)
    }

    var enabled by rememberSaveable {
        mutableStateOf(
            preferences.getBoolean("enabled", false)
        )
    }

    var master by rememberSaveable {
        mutableFloatStateOf(
            preferences.getFloat("master", 50f).coerceIn(50f, 100f)
        )
    }

    var bass by rememberSaveable {
        mutableFloatStateOf(
            preferences.getFloat("bass", 50f).coerceIn(50f, 100f)
        )
    }

    var mid by rememberSaveable {
        mutableFloatStateOf(
            preferences.getFloat("mid", 50f).coerceIn(50f, 100f)
        )
    }

    var treble by rememberSaveable {
        mutableFloatStateOf(
            preferences.getFloat("treble", 50f).coerceIn(50f, 100f)
        )
    }


    fun savePreferences() {
        preferences.edit()
            .putBoolean("enabled", enabled)
            .putFloat("master", master)
            .putFloat("bass", bass)
            .putFloat("mid", mid)
            .putFloat("treble", treble)
            .apply()
    }

    LaunchedEffect(enabled) {
        if (enabled) {
            if (!GlobalAudioEffectsController.enable()) {
                enabled = false
                savePreferences()
            } else {
                GlobalAudioEffectsController.setMasterPercent(master)
                GlobalAudioEffectsController.setBassPercent(bass)
                GlobalAudioEffectsController.setMidPercent(mid)
                GlobalAudioEffectsController.setTreblePercent(treble)
            }
        } else {
            GlobalAudioEffectsController.disable()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.VolumeUp,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.width(16.dp))

            Text(
                text = "Sound boost",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium
            )

            Switch(
                checked = enabled,
                onCheckedChange = { checked ->
                    enabled = checked
                    savePreferences()
                }
            )
        }

        if (enabled) {
            SoundBoostSlider(
                label = "Boost",
                value = master,
                enabled = enabled
            ) { value ->
                master = value
                bass = value
                mid = value
                treble = value
                GlobalAudioEffectsController.setMasterPercent(value)
                savePreferences()
            }

            SoundBoostSlider(
                label = "Bass",
                value = bass,
                enabled = enabled
            ) { value ->
                bass = value
                GlobalAudioEffectsController.setBassPercent(value)
                savePreferences()
            }

            SoundBoostSlider(
                label = "Mid",
                value = mid,
                enabled = enabled
            ) { value ->
                mid = value
                GlobalAudioEffectsController.setMidPercent(value)
                savePreferences()
            }

            SoundBoostSlider(
                label = "Treble",
                value = treble,
                enabled = enabled
            ) { value ->
                treble = value
                GlobalAudioEffectsController.setTreblePercent(value)
                savePreferences()
            }

            Text(
                text = "Global device effects may affect other apps. 100% does not guarantee a safe speaker level.",
                modifier = Modifier.padding(start = 40.dp, top = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SoundBoostSlider(
    label: String,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    val highColor = MaterialTheme.colorScheme.error.copy(alpha = 0.42f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 40.dp, top = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "${value.roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = if (value >= 80f) {
                    highColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = 50f..100f,
            steps = 49
        )
    }
}