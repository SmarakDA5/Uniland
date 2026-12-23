package com.smarak.uniland.feature.dragdrop

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.smarak.core.common.SharePayload
import com.smarak.core.datastore.UnilandPreferences
import com.smarak.core.design.UniCard
import com.smarak.core.design.UniDesign
import com.smarak.core.design.UniSectionHeader
import com.smarak.core.design.UniTheme
import com.smarak.core.rust.UnilandNative
import kotlinx.coroutines.launch

data class ShareTargetApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
)

fun extractSharePayload(intent: Intent?): SharePayload {
    if (intent == null) return SharePayload()
    val mime = intent.type ?: "text/plain"
    val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
    val text = intent.getStringExtra(Intent.EXTRA_TEXT)
    val uris = mutableListOf<Uri>()
    when (intent.action) {
        Intent.ACTION_SEND -> {
            val stream = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (stream != null) uris.add(stream)
        }
        Intent.ACTION_SEND_MULTIPLE -> {
            val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION") intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
            }
            if (list != null) uris.addAll(list)
        }
    }
    return SharePayload(text = text, subject = subject, uris = uris, mimeType = mime)
}

fun queryInstalledShareApps(context: Context, mimeType: String = "*/*"): List<ShareTargetApp> {
    val pm = context.packageManager
    val probe = Intent(Intent.ACTION_SEND).apply { type = mimeType }
    val resolved = pm.queryIntentActivities(probe, 0)
    return resolved
        .map { it.activityInfo.applicationInfo }
        .distinctBy { it.packageName }
        .filter { it.packageName != context.packageName }
        .map { info ->
            ShareTargetApp(
                packageName = info.packageName,
                label = pm.getApplicationLabel(info).toString(),
                icon = runCatching { pm.getApplicationIcon(info) }.getOrNull(),
            )
        }
        .sortedBy { it.label.lowercase() }
}

/**
 * Reliable share-target Activity for Pull-to-Send Quick Share Shelf.
 * Handles `ACTION_SEND`, `ACTION_SEND_MULTIPLE`, and `com.smarak.ecosystem.ACTION_SHARE_SHELF`.
 */
class ShareTargetActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val payload = extractSharePayload(intent)
        val prefs = UnilandPreferences(applicationContext)

        setContent {
            val settings by prefs.settingsFlow.collectAsState(initial = com.smarak.core.common.UnilandSettings())
            UniTheme(
                darkTheme = settings.shared.darkTheme,
                followSystem = settings.shared.followSystemTheme,
                accentId = settings.shared.accentId,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(UniDesign.colors.background)
                        .padding(top = 48.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
                ) {
                    ShareShelfScreen(
                        prefs = prefs,
                        initialPayload = payload,
                        onClose = { finish() },
                    )
                }
            }
        }
    }
}

@Composable
fun ShareShelfScreen(
    prefs: UnilandPreferences,
    initialPayload: SharePayload = SharePayload(),
    onClose: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by prefs.settingsFlow.collectAsState(initial = com.smarak.core.common.UnilandSettings())
    val notes by prefs.quickNotesFlow.collectAsState(initial = emptyList())

    var draftText by remember { mutableStateOf(initialPayload.text.orEmpty()) }
    var searchQuery by remember { mutableStateOf("") }
    var showAllApps by remember { mutableStateOf(false) }

    val allApps = remember { queryInstalledShareApps(context, initialPayload.mimeType.ifBlank { "*/*" }) }
    val pinnedApps = remember(settings.pinnedSharePackages, allApps) {
        if (settings.pinnedSharePackages.isNotEmpty()) {
            settings.pinnedSharePackages.mapNotNull { pkg -> allApps.firstOrNull { it.packageName == pkg } }
        } else {
            // Sensible initial pins (WhatsApp, Telegram, Drive, Notes if installed, else top 6)
            val preferred = listOf("com.whatsapp", "org.telegram.messenger", "com.google.android.apps.docs", "com.google.android.keep")
            val hits = preferred.mapNotNull { p -> allApps.firstOrNull { it.packageName == p } }
            (hits + allApps.filterNot { it in hits }).take(6)
        }
    }

    val filteredApps = remember(allApps, searchQuery) {
        if (searchQuery.isBlank()) allApps
        else allApps
            .map { it to UnilandNative.scoreFuzzy(it.label, searchQuery) }
            .filter { it.second >= 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    fun dispatchToPackage(pkg: String?) {
        val intent = if (initialPayload.uris.size > 1) {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = initialPayload.mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(initialPayload.uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = if (initialPayload.uris.isNotEmpty()) initialPayload.mimeType else "text/plain"
                if (draftText.isNotBlank()) putExtra(Intent.EXTRA_TEXT, draftText)
                if (initialPayload.uris.isNotEmpty()) {
                    putExtra(Intent.EXTRA_STREAM, initialPayload.uris.first())
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }
        if (pkg != null) {
            intent.setPackage(pkg)
            scope.launch { prefs.recordRecentShare(pkg) }
        }
        runCatching {
            context.startActivity(
                if (pkg == null) Intent.createChooser(intent, "Share via Origin Shelf") else intent,
            )
            onClose?.invoke()
        }.onFailure {
            Toast.makeText(context, "Destination does not accept this content type", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Pull-to-Send Shelf",
                style = MaterialTheme.typography.headlineMedium,
                color = UniDesign.colors.textPrimary,
            )
            Text(
                text = "Drop text, links, images, or files and hand off to your pinned apps instantly.",
                style = MaterialTheme.typography.bodySmall,
                color = UniDesign.colors.textSecondary,
            )
        }

        // In-app Drop Zone
        item {
            UniCard {
                Text(
                    text = if (initialPayload.uris.isNotEmpty()) {
                        "${initialPayload.uris.size} attachment(s) ready to share"
                    } else "Quick Share Payload",
                    style = MaterialTheme.typography.titleMedium,
                    color = UniDesign.colors.textPrimary,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Paste text or URL to send…") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Uniland", draftText))
                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = {
                            if (draftText.isNotBlank()) {
                                scope.launch { prefs.addQuickNote(draftText) }
                                Toast.makeText(context, "Saved as Quick Note", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.NoteAdd, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Note")
                    }
                    Button(
                        onClick = { dispatchToPackage(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = UniDesign.colors.accent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sheet")
                    }
                }
            }
        }

        // 6 Pinned Destinations
        item {
            UniSectionHeader(
                title = "Pinned Destinations (${pinnedApps.size}/6)",
                trailing = {
                    Text(
                        text = if (showAllApps) "Done" else "Edit Pins",
                        color = UniDesign.colors.accent,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clickable { showAllApps = !showAllApps },
                    )
                },
            )
            UniCard {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.height(176.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    userScrollEnabled = false,
                ) {
                    items(pinnedApps.take(6)) { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { dispatchToPackage(app.packageName) }
                                .padding(6.dp),
                        ) {
                            if (app.icon != null) {
                                val bmp = remember(app.packageName) { app.icon.toBitmap(96, 96).asImageBitmap() }
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(UniDesign.colors.accentSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(app.label.take(1), fontWeight = FontWeight.Bold, color = UniDesign.colors.accent)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = UniDesign.colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }

        // Pin picker / fuzzy search (Rust!)
        if (showAllApps) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    placeholder = { Text("Search installed share targets…") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            items(filteredApps.take(24), key = { it.packageName }) { app ->
                val isPinned = app.packageName in pinnedApps.map { it.packageName }
                UniCard(
                    containerColor = if (isPinned) UniDesign.colors.cardElevated else UniDesign.colors.card,
                    onClick = {
                        scope.launch {
                            prefs.update { s ->
                                val base = if (s.pinnedSharePackages.isNotEmpty()) s.pinnedSharePackages
                                else pinnedApps.map { it.packageName }
                                val next = if (app.packageName in base) base - app.packageName
                                else (base + app.packageName).take(6)
                                s.copy(pinnedSharePackages = next)
                            }
                        }
                    },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = UniDesign.colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (isPinned) UniDesign.colors.accent else UniDesign.colors.textSecondary,
                        )
                    }
                }
            }
        }

        // Recent Quick Notes
        if (notes.isNotEmpty()) {
            item { UniSectionHeader("Quick Notes") }
            items(notes.take(8), key = { it.id }) { note ->
                UniCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = note.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = UniDesign.colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        IconButton(onClick = { scope.launch { prefs.deleteQuickNote(note.id) } }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = UniDesign.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
