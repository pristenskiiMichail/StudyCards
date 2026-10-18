package ru.uk01.studycards.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import kotlin.math.roundToInt

internal enum class PhotoTarget { CARD, QUESTION }

internal data class StudyPhotoSlot(val deckId: Long, val target: PhotoTarget, val itemIndex: Int)

internal val studyPhotoTypes = arrayOf("image/jpeg", "image/png", "image/webp")
private const val maximumPhotoBytes = 10_000_000L
private const val maximumPreviewSide = 1200

internal class PhotoTooLarge : IOException()

internal class LocalStudyPhotos(context: Context) {
    private val resolver = context.contentResolver
    private val directory = File(context.filesDir, "study-photos")
    private val drafts = File(context.filesDir, "study-photo-drafts")

    fun read(slot: StudyPhotoSlot): Bitmap? = destination(slot).takeIf(File::isFile)?.let(::decodePreview)

    fun file(slot: StudyPhotoSlot): File? = destination(slot).takeIf(File::isFile)

    fun validate(file: File) {
        require(file.length() in 1..maximumPhotoBytes)
        decodePreview(file).recycle()
    }

    fun install(slot: StudyPhotoSlot, file: File) {
        ensureDirectory(directory)
        val target = destination(slot)
        val candidate = File.createTempFile("photo-", ".tmp", directory)
        try {
            file.copyTo(candidate, overwrite = true)
            movePhoto(candidate, target)
        } finally {
            candidate.delete()
        }
    }

    fun removeDeck(deckId: Long) {
        directory.listFiles { _, name -> name.startsWith("$deckId-") && name.endsWith(".photo") }
            ?.forEach { Files.deleteIfExists(it.toPath()) }
    }

    fun replace(slot: StudyPhotoSlot, uri: Uri): Bitmap = copyPhoto(uri, destination(slot))

    fun stageDraft(key: String, uri: Uri): Bitmap = copyPhoto(uri, draft(key))

    fun readDraft(key: String): Bitmap? = draft(key).takeIf(File::isFile)?.let(::decodePreview)

    fun discardDraft(key: String) {
        Files.deleteIfExists(draft(key).toPath())
    }

    fun draftFile(key: String): File = draft(key).also { check(it.isFile) { "Черновик фото не найден." } }

    private fun copyPhoto(uri: Uri, target: File): Bitmap {
        val folder = checkNotNull(target.parentFile)
        ensureDirectory(folder)
        val candidate = File.createTempFile("photo-", ".tmp", folder)
        try {
            val source = resolver.openInputStream(uri) ?: throw IOException("Unable to open photo")
            source.use { input ->
                candidate.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var size = 0L
                    var count = input.read(buffer)
                    while (count != -1) {
                        size += count
                        if (size > maximumPhotoBytes) throw PhotoTooLarge()
                        output.write(buffer, 0, count)
                        count = input.read(buffer)
                    }
                }
            }
            val preview = decodePreview(candidate)
            movePhoto(candidate, target)
            return preview
        } finally {
            candidate.delete()
        }
    }

    private fun ensureDirectory(folder: File) {
        if (!folder.isDirectory && !folder.mkdirs() && !folder.isDirectory) {
            throw IOException("Unable to create photo directory")
        }
    }

    private fun movePhoto(source: File, target: File) {
        Files.move(
            source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE
        )
    }

    fun remove(slot: StudyPhotoSlot) {
        Files.deleteIfExists(destination(slot).toPath())
    }

    private fun destination(slot: StudyPhotoSlot): File =
        File(directory, "${slot.deckId}-${slot.target.name}-${slot.itemIndex}.photo")

    private fun draft(key: String): File = File(drafts, "${UUID.fromString(key)}.photo")

    private fun decodePreview(file: File): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            require(info.mimeType in studyPhotoTypes)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val size = info.size
            val longest = maxOf(size.width, size.height)
            if (longest > maximumPreviewSide) {
                val scale = maximumPreviewSide.toFloat() / longest
                decoder.setTargetSize(
                    (size.width * scale).roundToInt().coerceAtLeast(1),
                    (size.height * scale).roundToInt().coerceAtLeast(1)
                )
            }
        }
}
