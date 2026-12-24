package com.bharath.homeforge.data

import java.time.format.DateTimeFormatter
import java.time.ZoneId
import java.time.LocalDateTime
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class ProgressPhoto(val time: Long, val file: File)

/**
 * Progress photos, kept in the app's private storage. Other apps and the gallery can't see them, and they are
 * left out of the phone's cloud backup (see res/xml/data_extraction_rules.xml).
 */
class ProgressPhotoStore private constructor(private val context: Context) {

    private val folder = File(context.filesDir, "progress_photos")
    private val capture = File(context.cacheDir, "camera/capture.jpg")
    private val state = MutableStateFlow(list())

    /** Oldest first. */
    val photos: StateFlow<List<ProgressPhoto>> = state.asStateFlow()

    /** Where the camera app should put its picture. */
    fun captureUri(): Uri {
        capture.parentFile?.mkdirs()
        return FileProvider.getUriForFile(context, "${context.packageName}.files", capture)
    }

    suspend fun addCaptured() = withContext(Dispatchers.IO) {
        try {
            add(Uri.fromFile(capture))
        } finally {
            capture.delete()
        }
    }

    /** Saves a smaller copy. Rewriting the picture also drops its location and other hidden details. */
    suspend fun add(source: Uri) = withContext(Dispatchers.IO) {
        fun <T> read(block: (java.io.InputStream) -> T): T =
            (context.contentResolver.openInputStream(source) ?: error("Could not open the picture.")).use(block)

        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        read { BitmapFactory.decodeStream(it, null, size) }
        val exif = runCatching { read { ExifInterface(it) } }.getOrNull()
        val degrees = (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)).let {
            when (it) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(size.outWidth, size.outHeight, MAX_SIDE) }
        val raw = read { BitmapFactory.decodeStream(it, null, options) } ?: error("This file isn't a picture.")
        val upright = if (degrees == 0f) raw else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(degrees) }, true)

        folder.mkdirs()
        // An older picture from the gallery belongs on the day it was taken.
        val now = System.currentTimeMillis()
        var time = exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)?.let(::takenAt)?.takeIf { it in 1..now } ?: now
        while (File(folder, "$time.jpg").exists()) time++
        // Written under another name first, so a failure never leaves half a photo in the list.
        val partial = File(folder, "$time.part")
        partial.outputStream().use { upright.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        check(partial.renameTo(File(folder, "$time.jpg"))) { "Could not save the picture." }
        state.value = list()
    }

    suspend fun delete(photo: ProgressPhoto) = withContext(Dispatchers.IO) {
        photo.file.delete()
        state.value = list()
    }

    private fun list(): List<ProgressPhoto> = folder.listFiles().orEmpty()
        .filter { it.extension == "jpg" }
        .mapNotNull { file -> file.nameWithoutExtension.toLongOrNull()?.let { ProgressPhoto(it, file) } }
        .sortedBy { it.time }

    companion object {
        private const val MAX_SIDE = 1600

        /** Reads the date a camera writes into its pictures, such as "2026:12:24 18:30:00". */
        fun takenAt(text: String): Long? = runCatching {
            LocalDateTime.parse(text.trim(), DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss"))
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrNull()

        /** The power of two that shrinks a picture to no less than [target] on its longer side. */
        fun sampleSize(width: Int, height: Int, target: Int): Int {
            var sample = 1
            while (maxOf(width, height) / (sample * 2) >= target) sample *= 2
            return sample
        }

        fun load(file: File, target: Int): Bitmap? {
            val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, size)
            return BitmapFactory.decodeFile(
                file.path,
                BitmapFactory.Options().apply { inSampleSize = sampleSize(size.outWidth, size.outHeight, target) },
            )
        }

        @Volatile
        private var instance: ProgressPhotoStore? = null

        fun get(context: Context): ProgressPhotoStore =
            instance ?: synchronized(this) { instance ?: ProgressPhotoStore(context.applicationContext).also { instance = it } }
    }
}
