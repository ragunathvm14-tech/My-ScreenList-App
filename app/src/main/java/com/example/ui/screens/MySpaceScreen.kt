package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CustomCollectionEntity
import com.example.data.ProfileEntity
import com.example.data.tmdb.MediaItem
import com.example.ui.AppUiState
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.TmdbPosterCard
import com.example.ui.theme.CrimsonBanned

/**
 * Pixel-inspired redesign of Screenshot 5 ("My Space"):
 * - Top Brand Star + Settings action
 * - Profiles row with large circular Photo-Picker avatars, profile names (no "Primary"), Edit, and + Add button
 * - Custom Collections (create, rename, delete, edit offline-saved movies)
 * - Watched Movies horizontal shelf (available offline!)
 * - Watchlist horizontal shelf (available offline!)
 */
@Composable
fun MySpaceScreen(
    state: AppUiState,
    onOpenSettings: () -> Unit,
    onSwitchProfile: (ProfileEntity) -> Unit,
    onCreateProfile: (String, String, String, List<String>, Uri?, String?) -> Unit,
    onUpdateProfile: (ProfileEntity, Uri?) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onRenameCollection: (CustomCollectionEntity, String) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onRemoveFromCollection: (String, String) -> Unit,
    onItemClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateProfile by remember { mutableStateOf(false) }
    var editProfileTarget by remember { mutableStateOf<ProfileEntity?>(null) }
    var showCreateCollection by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CustomCollectionEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF1A102A),
                        0.28f to Color(0xFF0B0E17),
                        1.0f to Color(0xFF0A0C12)
                    )
                )
            ),
        contentPadding = PaddingValues(top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Top Header (matches Screenshot 5!)
        item(key = "myspace_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "My Screenlist",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
                Surface(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    modifier = Modifier.testTag("open_help_settings_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Text("Help & Settings", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        // Profiles Row with Uploaded Avatar Photos + Add Button (exact match to Screenshot 5!)
        item(key = "profiles_row") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Profiles", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { editProfileTarget = state.activeProfile }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("edit_active_profile_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(state.profiles, key = { it.id }) { profile ->
                        val isActive = profile.id == state.activeProfile?.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable { onSwitchProfile(profile) }
                        ) {
                            Box {
                                ProfileAvatar(
                                    name = profile.name,
                                    avatarUri = profile.avatarUri,
                                    size = 64.dp,
                                    isActive = isActive
                                )
                                if (profile.hasPin) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF141824)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Lock, contentDescription = "PIN protected", tint = Color.White, modifier = Modifier.size(11.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = profile.name,
                                color = if (isActive) Color.White else Color(0xFF94A3B8),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Circular "+ Add" Profile Button
                    item(key = "add_profile_circle") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable { showCreateProfile = true }
                                .testTag("myspace_add_profile")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF23283A)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add profile", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Add", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Offline My List Storage Banner (compact & lightweight!)
        item(key = "offline_banner") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF161B29),
                border = BorderStroke(1.dp, Color(0xFF262F47)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("My Collections (Offline Ready)", color = Color.White, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Saved lists stay available offline • Storage used: ${state.storageUsedKb} KB",
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = { showCreateCollection = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("myspace_new_collection")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }
        }

        // Watchlist Shelf (exact Screenshot 5 style!)
        item(key = "watchlist_shelf") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Watchlist",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (state.watchlist.isEmpty()) {
                    EmptyShelfHint("Movies & shows you add to Watchlist will show here offline.")
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.watchlist, key = { "wl_${it.first.key}" }) { (item, entry) ->
                            TmdbPosterCard(item = item, watchEntry = entry, width = 114.dp, onClick = { onItemClick(item) })
                        }
                    }
                }
            }
        }

        // Watched Movies Shelf
        item(key = "watched_shelf") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Watched Movies & Series",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (state.watchedList.isEmpty()) {
                    EmptyShelfHint("Mark any title as Watched to track it here.")
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.watchedList, key = { "wd_${it.first.key}" }) { (item, entry) ->
                            TmdbPosterCard(item = item, watchEntry = entry, width = 114.dp, onClick = { onItemClick(item) })
                        }
                    }
                }
            }
        }

        // Custom Collections List (with Edit / Rename / Delete & Horizontal Movies!)
        items(state.customCollections, key = { it.id }) { collection ->
            val items = state.titlesForCollection(collection.id)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(collection.name, color = Color.White, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("(${items.size})", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                    }
                    Row {
                        IconButton(onClick = { renameTarget = collection }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Rename", tint = Color(0xFFCBD5E1), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteCollection(collection.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = CrimsonBanned, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (items.isEmpty()) {
                    EmptyShelfHint("Open any movie and tap \"Add to My Collection\" to save it here.")
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items, key = { "${collection.id}_${it.key}" }) { item ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                TmdbPosterCard(item = item, watchEntry = state.watchEntriesMap[item.key], width = 112.dp, onClick = { onItemClick(item) })
                                TextButton(onClick = { onRemoveFromCollection(collection.id, item.key) }) {
                                    Text("Remove", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateProfile) {
        ProfilePhotoDialog(
            dialogTitle = "Create Profile",
            initial = null,
            onDismiss = { showCreateProfile = false },
            onSave = { name, dob, country, langs, avatarUri, pin ->
                onCreateProfile(name, dob, country, langs, avatarUri, pin)
                showCreateProfile = false
            }
        )
    }

    editProfileTarget?.let { target ->
        ProfilePhotoDialog(
            dialogTitle = "Edit Profile",
            initial = target,
            onDismiss = { editProfileTarget = null },
            onSave = { name, dob, country, langs, avatarUri, _ ->
                onUpdateProfile(
                    target.copy(
                        name = name,
                        dateOfBirth = dob,
                        country = country,
                        preferredMovieLanguagesCsv = langs.joinToString(",")
                    ),
                    avatarUri
                )
                editProfileTarget = null
            }
        )
    }

    if (showCreateCollection) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCollection = false },
            title = { Text("New Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Collection Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onCreateCollection(name, desc); showCreateCollection = false }, enabled = name.isNotBlank()) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateCollection = false }) { Text("Cancel") } }
        )
    }

    renameTarget?.let { col ->
        var name by remember(col.id) { mutableStateOf(col.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Collection") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = { onRenameCollection(col, name); renameTarget = null }, enabled = name.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun EmptyShelfHint(text: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF141824),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = text,
            color = Color(0xFF94A3B8),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
fun ProfilePhotoDialog(
    dialogTitle: String,
    initial: ProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, List<String>, Uri?, String?) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var dob by remember { mutableStateOf(initial?.dateOfBirth ?: "2000-01-01") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var optionalPin by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker!
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                ) {
                    if (selectedUri != null) {
                        AsyncImage(
                            model = selectedUri,
                            contentDescription = "Selected photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        ProfileAvatar(
                            name = name.ifBlank { "?" },
                            avatarUri = initial?.avatarUri,
                            size = 88.dp,
                            isActive = true
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = "Upload photo", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Text("Tap circle to upload picture", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dob,
                    onValueChange = { dob = it },
                    label = { Text("Date of Birth (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (initial == null) {
                    OutlinedTextField(
                        value = optionalPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) optionalPin = it },
                        label = { Text("Optional 4-digit PIN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        dob.trim(),
                        initial?.country ?: "IN",
                        initial?.preferredMovieLanguages ?: listOf("ta", "en"),
                        selectedUri,
                        optionalPin.takeIf { it.length == 4 }
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
