package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProfileEntity
import com.example.data.tmdb.TmdbGenres
import com.example.data.tmdb.TmdbLanguages
import com.example.ui.AppUiState
import com.example.ui.components.PinKeypadDialog
import com.example.ui.components.ProfileAvatar
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.CrimsonBanned
import com.example.ui.theme.LocalScreenlistDarkTheme
import com.example.ui.theme.ThemeModePreference
import kotlinx.coroutines.launch

/**
 * Redesigned Settings screen:
 * - Centered circular profile picture (tap to upload from mobile gallery!) + profile name & email
 * - Switch / Create profiles cleanly inside Settings (removed from My Collection)
 * - Account & Email section (honest local-device notice for cloud verification/sync)
 * - Privacy & Security (4-digit salted SHA-256 PIN lock to unlock profile collection)
 * - Parental Control (Filter 18+ ON/OFF + strictly 7+, 13+, 16+, 18+ tiers)
 * - Appearance & Theme (Dark / Light / System + accent swatches)
 * - Offline Storage & JSON Backup + TMDB status
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HelpSettingsScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onEditProfile: (ProfileEntity) -> Unit,
    onSwitchProfile: (ProfileEntity) -> Unit,
    onCreateProfile: (String, String, String, List<String>, Uri?, String?) -> Unit,
    onUpdateProfileAvatar: (ProfileEntity, Uri) -> Unit,
    onSaveProfileEmail: (String) -> Unit,
    onSetProfilePin: (ProfileEntity, String?) -> Unit,
    onSetAgeFilter: (Boolean) -> Unit,
    onSetMaxAgeTier: (String) -> Unit,
    onSetPreferredLanguages: (List<String>) -> Unit = {},
    onSetThemeMode: (ThemeModePreference) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onManageVaultPassword: () -> Unit = {},
    onSetOfflineSaveEnabled: (Boolean) -> Unit = {},
    onApplyTmdbApiKey: (String) -> Unit = {},
    onUseFreeCatalog: () -> Unit = {},
    onExportJson: suspend () -> String,
    onPreviewImport: (String) -> Unit,
    onConfirmImport: (Boolean) -> Unit,
    onDismissImport: () -> Unit,
    onNotify: (String) -> Unit,
    showBackButton: Boolean = true
) {
    if (showBackButton) BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val isDark = LocalScreenlistDarkTheme.current

    var expandLanguage by remember { mutableStateOf(false) }
    var expandSecurity by remember { mutableStateOf(false) }
    var expandParental by remember { mutableStateOf(false) }
    var expandAppearance by remember { mutableStateOf(false) }
    var expandStorage by remember { mutableStateOf(false) }
    var expandApiSource by remember { mutableStateOf(false) }
    var pinSetupTarget by remember { mutableStateOf<ProfileEntity?>(null) }
    var showCreateProfileDialog by remember { mutableStateOf(false) }

    val activeProfile = state.activeProfile

    // Zero-permission Android Photo Picker directly on the centered Settings avatar!
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && activeProfile != null) {
            onUpdateProfileAvatar(activeProfile, uri)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    onNotify("Backup exported")
                }.onFailure { onNotify("Export failed") }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Empty")
                onPreviewImport(json)
            }.onFailure { onNotify("Could not read file") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        if (showBackButton) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.onBackground)
                }
                Text("Settings", color = colors.onBackground, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            // Centered Hero Profile Header (Picture from Gallery + Name + Email)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = if (isDark) 0.18f else 0.08f),
                                colors.background
                            )
                        )
                    )
                    .padding(top = 20.dp, bottom = 18.dp, start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clickable(enabled = activeProfile != null) {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("settings_profile_avatar")
                    ) {
                        ProfileAvatar(
                            name = activeProfile?.name ?: "My Profile",
                            avatarUri = activeProfile?.avatarUri,
                            size = 96.dp,
                            isActive = true
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.primary)
                                .border(2.dp, colors.background, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = "Upload profile photo from gallery",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = activeProfile?.name ?: "My Profile",
                        color = colors.onBackground,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Tap photo to pick from gallery",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { activeProfile?.let(onEditProfile) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile")
                        }
                        Button(
                            onClick = { showCreateProfileDialog = true },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Profile")
                        }
                    }

                    // Profile Switcher Strip (if multiple profiles exist)
                    if (state.profiles.size > 1) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(state.profiles, key = { it.id }) { profile ->
                                val active = profile.id == activeProfile?.id
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(62.dp)
                                        .clickable { onSwitchProfile(profile) }
                                ) {
                                    Box {
                                        ProfileAvatar(
                                            name = profile.name,
                                            avatarUri = profile.avatarUri,
                                            size = 46.dp,
                                            isActive = active
                                        )
                                        if (profile.hasPin) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.background),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Filled.Lock, contentDescription = "PIN locked", tint = colors.onBackground, modifier = Modifier.size(10.dp))
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = profile.name,
                                        color = if (active) colors.primary else colors.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            // 0. Recommended Movie Language (shows selected languages FIRST in Explore!)
            val currentPrefLangs = state.preferredLanguageIsos
            val prefLangSummary = currentPrefLangs.joinToString(", ") { TmdbLanguages.displayEnglish(it) }
            SettingsMenuRow(
                icon = Icons.Filled.Language,
                title = "Recommended Movie Language",
                subtitle = "$prefLangSummary • Shows first in Explore",
                expanded = expandLanguage,
                isExpandable = true,
                onClick = { expandLanguage = !expandLanguage }
            )
            AnimatedVisibility(visible = expandLanguage) {
                var draftLangs by remember(currentPrefLangs) { mutableStateOf(currentPrefLangs) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 58.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tap languages in the order you prefer. Your selected languages appear first at the top of Explore.",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (draftLangs.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.primaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Priority: " + draftLangs.mapIndexed { idx, iso ->
                                    "${idx + 1}. ${TmdbLanguages.displayEnglish(iso)}"
                                }.joinToString("  •  "),
                                color = colors.onPrimaryContainer,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TmdbLanguages.recommendOptions.forEach { (label, iso) ->
                            val selected = iso in draftLangs
                            val rank = draftLangs.indexOf(iso)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    draftLangs = if (selected) {
                                        if (draftLangs.size > 1) draftLangs - iso else draftLangs
                                    } else {
                                        draftLangs + iso
                                    }
                                },
                                label = {
                                    Text(if (selected && rank >= 0) "${rank + 1}. $label" else label)
                                },
                                modifier = Modifier.testTag("pref_lang_chip_$iso")
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onSetPreferredLanguages(draftLangs)
                            expandLanguage = false
                        },
                        enabled = draftLangs.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_pref_languages_button")
                    ) {
                        Text("Save & Show First in Explore")
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

            // 1. Privacy & Security (PIN Lock to unlock profile collection!)
            SettingsMenuRow(
                icon = Icons.Filled.Security,
                title = "Privacy & Security",
                subtitle = if (activeProfile?.hasPin == true) "4-digit PIN lock enabled (SHA-256)" else "Set a 4-digit PIN to lock your profile collection",
                expanded = expandSecurity,
                isExpandable = true,
                onClick = { expandSecurity = !expandSecurity }
            )
            AnimatedVisibility(visible = expandSecurity && activeProfile != null) {
                activeProfile?.let { profile ->
                    Column(
                        modifier = Modifier.padding(start = 58.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Lock switching into \"${profile.name}\" and protect saved collections with a 4-digit PIN hashed locally using salted SHA-256.",
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (profile.hasPin) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { pinSetupTarget = profile }, modifier = Modifier.height(48.dp)) {
                                    Text("Change PIN")
                                }
                                OutlinedButton(onClick = { onSetProfilePin(profile, null) }, modifier = Modifier.height(48.dp)) {
                                    Text("Remove PIN")
                                }
                            }
                        } else {
                            Button(onClick = { pinSetupTarget = profile }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Set 4-Digit PIN")
                            }
                        }

                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                        Text(
                            text = "Hidden Notes & Collections Password",
                            color = colors.onSurface,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (state.hasVaultPassword) {
                                "Vault password active (salted SHA-256). Required to open hidden notes and collections."
                            } else {
                                "Set a password to protect your hidden notes and hidden collections."
                            },
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedButton(
                            onClick = onManageVaultPassword,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("manage_vault_password_button")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.hasVaultPassword) "Change / Remove Vault Password" else "Set Vault Password")
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

            // 3. Application Mode: Normal Mode vs Adult Mode
            activeProfile?.let { profile ->
                val isAdultMode = !profile.ageFilterEnabled
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Application Mode",
                        color = colors.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Choose Normal Mode (strictly family & general catalog) or Adult Mode (unlocks 18+ mature cinema, uncut editions & adult catalog across all categories).",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            onClick = { onSetAgeFilter(true) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (!isAdultMode) colors.primaryContainer else colors.surface,
                            border = BorderStroke(1.dp, if (!isAdultMode) colors.primary else colors.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("normal_mode_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = if (!isAdultMode) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Normal Mode",
                                    color = if (!isAdultMode) colors.onPrimaryContainer else colors.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Surface(
                            onClick = { onSetAgeFilter(false) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isAdultMode) colors.errorContainer else colors.surface,
                            border = BorderStroke(1.dp, if (isAdultMode) colors.error else colors.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("adult_mode_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (isAdultMode) colors.error else colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Adult Mode",
                                    color = if (isAdultMode) colors.onErrorContainer else colors.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

            // 4. Parental Control Age Limit (7+, 13+, 16+, Adult)
            SettingsMenuRow(
                icon = Icons.Filled.FamilyRestroom,
                title = "Parental Control",
                subtitle = if (state.filter18Plus) {
                    "Family Limit ON • Showing up to ${state.maxAllowedAgeTier}"
                } else {
                    "Unrestricted up to ${state.maxAllowedAgeTier}"
                },
                expanded = expandParental,
                isExpandable = true,
                onClick = { expandParental = !expandParental }
            )
            AnimatedVisibility(visible = expandParental && activeProfile != null) {
                activeProfile?.let { _ ->
                    Column(
                        modifier = Modifier.padding(start = 58.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Age Rating Limit", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TmdbGenres.parentalTierOptions.forEach { tier ->
                                FilterChip(
                                    selected = state.maxAllowedAgeTier == tier,
                                    onClick = { onSetMaxAgeTier(tier) },
                                    label = { Text(if (tier == "Adult") "18+ / Adult" else tier) }
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

            // 4. Appearance & Theme (Working Dark / Light / System!)
            SettingsMenuRow(
                icon = Icons.Filled.Palette,
                title = "Appearance & Theme",
                subtitle = "${state.themeMode.label} • ${state.accentPreset.label}",
                expanded = expandAppearance,
                isExpandable = true,
                onClick = { expandAppearance = !expandAppearance }
            )
            AnimatedVisibility(visible = expandAppearance) {
                Column(
                    modifier = Modifier.padding(start = 58.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeModePreference.entries.forEach { mode ->
                            FilterChip(
                                selected = state.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Text("Accent Color", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = state.accentPreset == preset
                            val swatchColor = if (isDark) preset.darkPrimary else preset.lightPrimary
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clickable { onSetAccentPreset(preset) }
                                    .testTag("accent_preset_${preset.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) colors.onBackground else colors.outlineVariant,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Filled.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = preset.label,
                                    color = if (selected) colors.primary else colors.onSurfaceVariant,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

            // 5. Offline Storage & Backup
            SettingsMenuRow(
                icon = Icons.Filled.Download,
                title = "Offline Storage & Backup",
                subtitle = if (state.offlineSaveEnabled) "Offline save ON • ${state.storageUsedKb} KB used" else "Offline save optional (OFF) • Export / Import JSON",
                expanded = expandStorage,
                isExpandable = true,
                onClick = { expandStorage = !expandStorage }
            )
            AnimatedVisibility(visible = expandStorage) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 58.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offline Save (Optional)", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Turn on only if you want saved titles kept offline.",
                                color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = state.offlineSaveEnabled,
                            onCheckedChange = onSetOfflineSaveEnabled
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { exportLauncher.launch("my_screenlist_backup.json") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Export") }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Import") }
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

            // 6. Catalog Source & Optional TMDB API Key
            SettingsMenuRow(
                icon = Icons.Filled.CloudDone,
                title = "Catalog Source & TMDB API",
                subtitle = when {
                    state.customTmdbApiKey.isNotBlank() -> "TMDB API Key Active (Custom)"
                    state.isApiKeyConfigured -> "TMDB Connected (via Secrets)"
                    else -> "Free Live Online Catalog (Default)"
                },
                expanded = expandApiSource,
                onClick = { expandApiSource = !expandApiSource }
            )
            AnimatedVisibility(visible = expandApiSource) {
                var apiKeyDraft by remember(state.customTmdbApiKey) { mutableStateOf(state.customTmdbApiKey) }
                var showApiKey by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Free catalog works by default with no key needed. Optionally paste your TMDB v3 API key below to load ratings, trailers, cast, and OTT availability directly from TMDB.",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = { Text("TMDB API Key (optional)") },
                        placeholder = { Text("Paste your TMDB v3 API key") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showApiKey = !showApiKey },
                                modifier = Modifier.testTag("toggle_tmdb_key_visibility")
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showApiKey) "Hide API key" else "Show API key"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tmdb_api_key_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onApplyTmdbApiKey(apiKeyDraft) },
                            enabled = !state.isValidatingApiKey && apiKeyDraft.trim().isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("apply_tmdb_key_button")
                        ) {
                            if (state.isValidatingApiKey) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Checking…")
                            } else {
                                Text("Apply Key")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                apiKeyDraft = ""
                                onUseFreeCatalog()
                            },
                            enabled = !state.isValidatingApiKey,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("use_free_catalog_button")
                        ) {
                            Text("Use Free")
                        }
                    }
                }
            }
        }

        // Clean Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (state.isApiKeyConfigured) "My Screenlist • Powered by TMDB" else "My Screenlist • Live Online Catalog",
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Text("App Version 4.0", color = colors.onSurfaceVariant.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
            Text("Developed by Ragunath", color = colors.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }

    if (showCreateProfileDialog) {
        ProfilePhotoDialog(
            dialogTitle = "Create Profile",
            initial = null,
            onDismiss = { showCreateProfileDialog = false },
            onSave = { name, dob, country, langs, uri, pin ->
                onCreateProfile(name, dob, country, langs, uri, pin)
                showCreateProfileDialog = false
            }
        )
    }

    pinSetupTarget?.let { target ->
        PinKeypadDialog(
            title = "Set 4-Digit PIN",
            subtitle = "Protects ${target.name} with a salted SHA-256 hash stored on this device.",
            onDismiss = { pinSetupTarget = null },
            onPinComplete = { pin ->
                onSetProfilePin(target, pin)
                pinSetupTarget = null
            }
        )
    }

    state.importPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = onDismissImport,
            containerColor = colors.surface,
            title = { Text("Import JSON Backup", color = colors.onSurface) },
            text = {
                Text(
                    "Found ${preview.profileCount} profile(s), ${preview.watchEntryCount} watch records, and ${preview.collectionCount} collections.",
                    color = colors.onSurfaceVariant
                )
            },
            confirmButton = { Button(onClick = { onConfirmImport(false) }) { Text("Merge") } },
            dismissButton = {
                Row {
                    TextButton(onClick = onDismissImport) { Text("Cancel") }
                    TextButton(onClick = { onConfirmImport(true) }) { Text("Replace", color = CrimsonBanned) }
                }
            }
        )
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    isExpandable: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.onBackground, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Icon(
            imageVector = when {
                isExpandable && expanded -> Icons.Filled.KeyboardArrowUp
                isExpandable -> Icons.Filled.KeyboardArrowDown
                else -> Icons.AutoMirrored.Filled.KeyboardArrowRight
            },
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}
