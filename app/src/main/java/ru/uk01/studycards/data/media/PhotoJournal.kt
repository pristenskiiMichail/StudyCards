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

    fun beginDeletion(deckId: Long, slot: StudyPhotoSlot? = null): File {
        ensureDirectory()
        val target = slot?.target?.name ?: "DECK"
        val position = slot?.itemIndex ?: 0
        val marker = File(directory, "$deckId-$target-$position.delete")
        write(marker, "$deckId $target $position")
        check(marker.isFile) { "Unable to save the deletion journal" }
        return marker
    }

    fun pendingDeletions(): List<File> =
        directory.listFiles { _, name -> name.endsWith(".delete") }.orEmpty().toList()

    fun finishDeletion(
        marker: File,
        exists: (Long, StudyPhotoSlot?) -> Boolean,
        forgetSchedule: (Long, Int?) -> Unit
    ) {
        val atomic = AtomicFile(marker)
        val (deck, target, position) = atomic.readFully().toString(Charsets.UTF_8).split(' ')
        val deckId = deck.toLong()
        val slot = if (target == "DECK") null else StudyPhotoSlot(deckId, PhotoTarget.valueOf(target), position.toInt())
        // The library is the commit record. A deletion interrupted before the commit leaves all related data intact.
        if (!exists(deckId, slot)) {
            if (slot?.target != PhotoTarget.QUESTION) forgetSchedule(deckId, slot?.itemIndex)
            if (slot == null) photos.removeDeck(deckId) else photos.remove(slot)
        }
        atomic.delete()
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
