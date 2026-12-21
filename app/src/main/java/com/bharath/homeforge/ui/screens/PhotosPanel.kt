package com.bharath.homeforge.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bharath.homeforge.data.ProgressPhoto
import com.bharath.homeforge.data.ProgressPhotoStore
import com.bharath.homeforge.data.epochDayOf
import com.bharath.homeforge.ui.theme.EmptyState
import com.bharath.homeforge.ui.theme.Plate
import com.bharath.homeforge.ui.theme.Segmented
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Your own photos: two side by side, with a strip below to choose which. */
@Composable
fun PhotosPanel(header: LazyListScope.() -> Unit) {
    val context = LocalContext.current
    val store = remember { ProgressPhotoStore.get(context) }
    val photos by store.photos.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var beforeTime by rememberSaveable { mutableStateOf<Long?>(null) }
    var afterTime by rememberSaveable { mutableStateOf<Long?>(null) }
    var choosingAfter by rememberSaveable { mutableStateOf(true) }
    var viewing by remember { mutableStateOf<ProgressPhoto?>(null) }

    fun save(action: suspend () -> Unit) {
        scope.launch {
            message = runCatching { action() }.fold(
                {
                    afterTime = null
                    null
                },
                { "That photo couldn't be saved. ${it.message.orEmpty()}".trim() },
            )
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken) save { store.addCaptured() }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) save { store.add(uri) }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        header()
        val before = photos.find { it.time == beforeTime } ?: photos.firstOrNull()
        val after = photos.find { it.time == afterTime } ?: photos.lastOrNull()
        if (before == null || after == null) {
            item {
                EmptyState(
                    Icons.Filled.PhotoCamera,
                    "No photos yet",
                    "Take one every two weeks or so, in the same spot and light. Changes show here before the scale does.",
                )
            }
        } else {
            item {
                Plate(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (photos.size == 1) {
                            // Smaller, so the buttons below stay in view.
                            LabelledPhoto(before, Modifier.fillMaxWidth(0.6f)) { viewing = before }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LabelledPhoto(before, Modifier.weight(1f)) { viewing = before }
                                LabelledPhoto(after, Modifier.weight(1f)) { viewing = after }
                            }
                            Text(gapText(before, after), style = MaterialTheme.typography.bodyLarge)
                            Segmented(
                                listOf(false to "Change left", true to "Change right"),
                                choosingAfter,
                                { choosingAfter = it },
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(photos, key = { it.time }) { photo ->
                                    val chosen = photo == if (choosingAfter) after else before
                                    Photo(
                                        photo,
                                        target = 240,
                                        label = "Compare with ${dateText(photo)}",
                                        modifier = Modifier
                                            .size(64.dp, 84.dp)
                                            .border(
                                                if (chosen) 3.dp else 0.dp,
                                                if (chosen) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                RoundedCornerShape(12.dp),
                                            ),
                                    ) { if (choosingAfter) afterTime = photo.time else beforeTime = photo.time }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        try {
                            camera.launch(store.captureUri())
                        } catch (_: ActivityNotFoundException) {
                            message = "This phone has no camera app. Choose a photo instead."
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Take photo") }
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Choose photo") }
            }
        }
        message?.let { item { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) } }
        item {
            Text(
                "Only this app can see these photos. They aren't in your gallery, the backup file or your phone's cloud backup, " +
                    "so uninstalling the app deletes them.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    viewing?.let { photo -> PhotoViewer(photo, onDelete = { scope.launch { store.delete(photo) } }, onDismiss = { viewing = null }) }
}

@Composable
private fun LabelledPhoto(photo: ProgressPhoto, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Photo(photo, target = 900, label = "Photo from ${dateText(photo)}", modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f), onClick = onClick)
        Text(dateText(photo), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun rememberPhoto(photo: ProgressPhoto, target: Int): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(null, photo, target) {
        value = withContext(Dispatchers.IO) { ProgressPhotoStore.load(photo.file, target)?.asImageBitmap() }
    }
    return bitmap
}

@Composable
private fun Photo(photo: ProgressPhoto, target: Int, label: String, modifier: Modifier, onClick: () -> Unit) {
    val bitmap = rememberPhoto(photo, target)
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClickLabel = label, onClick = onClick),
    ) {
        if (bitmap != null) Image(bitmap, contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun PhotoViewer(photo: ProgressPhoto, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Close", color = Color.White) }
                Text(dateText(photo), color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(start = 8.dp))
                TextButton(onClick = { confirming = true }) { Text("Delete", color = Color.White) }
            }
            rememberPhoto(photo, target = 1600)?.let {
                Image(it, contentDescription = "Photo from ${dateText(photo)}", contentScale = ContentScale.Fit, modifier = Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
    if (confirming) {
        ConfirmDialog(
            title = "Delete this photo?",
            text = "There is no other copy in the app, so it can't be brought back.",
            confirm = "Delete",
            dismiss = "Keep",
            onConfirm = {
                onDelete()
                onDismiss()
            },
            onDismiss = { confirming = false },
        )
    }
}

private fun dateText(photo: ProgressPhoto): String =
    LocalDate.ofEpochDay(epochDayOf(photo.time)).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))

private fun gapText(before: ProgressPhoto, after: ProgressPhoto): String {
    val days = kotlin.math.abs(epochDayOf(after.time) - epochDayOf(before.time))
    return when {
        days == 0L -> "Taken on the same day"
        days == 1L -> "1 day apart"
        days < 14 -> "$days days apart"
        else -> "${days / 7} weeks apart"
    }
}
