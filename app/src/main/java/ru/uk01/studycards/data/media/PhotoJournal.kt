package ru.uk01.studycards.data.media

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.nio.file.Files
import java.util.UUID
import ru.uk01.studycards.domain.library.AttachmentChange

internal class PhotoJournal(context: Context, private val photos: LocalStudyPhotos) {
    private val directory = File(context.filesDir, "study-photo-journal")

    fun apply(operation: String, slot: StudyPhotoSlot, change: AttachmentChange) {
        check(change != AttachmentChange.KEEP)
        ensureDirectory()
        val previous = photos.file(slot)
        if (previous != null) backup(operation).outputStream().use { output ->
            previous.inputStream().use { it.copyTo(output) }
            output.fd.sync()
        }
        write(marker(operation), "${slot.deckId} ${slot.target.name} ${slot.itemIndex} ${previous != null}")
        when (change) {
            AttachmentChange.REPLACE -> photos.install(slot, photos.draftFile(operation))
            AttachmentChange.REMOVE -> photos.remove(slot)
            AttachmentChange.KEEP -> Unit
        }
    }

    fun beginImport(deckId: Long) {
        ensureDirectory()
        write(importMarker(deckId), deckId.toString())
    }

    fun finishImport(deckId: Long, committed: Boolean) {
        if (!committed) photos.removeDeck(deckId)
        AtomicFile(importMarker(deckId)).delete()
    }

    fun recover(isSaved: (String) -> Boolean, hasDeck: (Long) -> Boolean) {
        directory.listFiles().orEmpty().forEach { file ->
            when (file.extension) {
                "edit" -> {
                    val operation = file.nameWithoutExtension
                    finish(operation, isSaved(operation))
                }
                "import" -> {
                    val id = file.nameWithoutExtension.toLong()
                    finishImport(id, hasDeck(id))
                }
            }
        }
    }

    fun finish(operation: String, committed: Boolean) {
        val marker = marker(operation)
        if (!marker.isFile) return
        if (!committed) {
            val (deck, target, index, hadPhoto) = AtomicFile(marker).readFully().toString(Charsets.UTF_8).split(' ')
            val slot = StudyPhotoSlot(deck.toLong(), PhotoTarget.valueOf(target), index.toInt())
            if (hadPhoto.toBoolean()) photos.install(slot, backup(operation)) else photos.remove(slot)
        }
        AtomicFile(marker).delete()
        Files.deleteIfExists(backup(operation).toPath())
        if (committed) photos.discardDraft(operation)
    }

    private fun write(file: File, value: String) {
        val atomic = AtomicFile(file)
        val output = atomic.startWrite()
        try {
            output.write(value.toByteArray(Charsets.UTF_8))
            atomic.finishWrite(output)
        } catch (error: Exception) {
            atomic.failWrite(output)
            throw error
        }
    }

    private fun ensureDirectory() {
        if (!directory.isDirectory) check(directory.mkdirs() || directory.isDirectory)
    }

    private fun marker(operation: String) = File(directory, "${UUID.fromString(operation)}.edit")
    private fun backup(operation: String) = File(directory, "${UUID.fromString(operation)}.previous")
    private fun importMarker(deckId: Long) = File(directory, "$deckId.import")
}
