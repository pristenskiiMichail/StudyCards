package ru.uk01.studycards.data.exchange

import android.content.Context
import android.net.Uri
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.time.Instant
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject
import ru.uk01.studycards.R
import ru.uk01.studycards.data.media.LocalStudyPhotos
import ru.uk01.studycards.data.media.PhotoTarget
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.domain.library.CardLink
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.DeckDraft
import ru.uk01.studycards.domain.library.DeckIcon
import ru.uk01.studycards.domain.library.DeckPackage
import ru.uk01.studycards.domain.library.Flashcard
import ru.uk01.studycards.domain.library.SamplePhoto
import ru.uk01.studycards.domain.library.normalized
import ru.uk01.studycards.domain.test.QuestionDifficulty
import ru.uk01.studycards.domain.test.QuestionType
import ru.uk01.studycards.domain.test.TestQuestion
import ru.uk01.studycards.domain.test.booleanChoices

internal class ImportedDeck(
    val material: DeckPackage,
    val cardImages: Map<Int, File>,
    val questionImages: Map<Int, File>,
    private val work: File
) : Closeable {
    val imageCount get() = (cardImages.values + questionImages.values).distinct().size
    override fun close() { work.deleteRecursively() }
}

private const val BytesPerImage = 10_000_000L
private const val BytesPerManifest = 64_000_000L

internal class DeckExchange(private val context: Context) {
    private val photos = LocalStudyPhotos(context)

    fun read(uri: Uri, existingIds: Set<String>): ImportedDeck {
        val temp = Files.createTempDirectory(context.cacheDir.toPath(), "deck-import-").toFile()
        try {
            val source = context.contentResolver.openInputStream(uri) ?: error("Не удалось открыть файл.")
            return source.buffered().use { input ->
                input.mark(4)
                val isZip = input.read() == 0x50 && input.read() == 0x4B
                input.reset()
                val images = mutableMapOf<String, File>()
                val manifest = if (isZip) unzip(input, temp, images) else input.readLimitedText()
                parse(manifest, images, temp, existingIds)
            }
        } catch (error: Exception) {
            temp.deleteRecursively()
            throw error
        }
    }

    private fun unzip(input: InputStream, temp: File, images: MutableMap<String, File>): String {
        val entries = mutableSetOf<String>()
        var manifest: String? = null
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name.removeSuffix("/")
                check(entries.add(name)) { "В архиве повторяется запись «$name»." }
                if (name == "set.json" && !entry.isDirectory) {
                    manifest = zip.readLimitedText()
                } else {
                    val isRoot = name == "images" && entry.isDirectory
                    check(isRoot || validImagePath(name)) { "Недопустимый путь в архиве «$name»." }
                    if (!entry.isDirectory) {
                        val image = File.createTempFile("image-", ".part", temp)
                        image.outputStream().use { zip.copyLimited(it, BytesPerImage) }
                        images[name] = image
                    }
                }
                zip.closeEntry()
            }
        }
        val json = checkNotNull(manifest) { "В архиве отсутствует set.json." }
        check(entries.any { it == "images" || it.startsWith("images/") }) {
            "В архиве отсутствует каталог images/."
        }
        return json
    }

    private fun parse(json: String, images: Map<String, File>, temp: File, existingIds: Set<String>): ImportedDeck {
        val root = JSONObject(json.removePrefix("\uFEFF"))
        check(root.string("version") == "1.0") { "Поддерживается версия файла 1.0." }
        val set = root.getJSONObject("set")
        val id = set.required("id")
        check(id !in existingIds) { "Набор с таким идентификатором уже существует." }
        val draft = DeckDraft(
            set.required("title"), set.optional("subject"), set.optional("topic"), set.optional("description"),
            icon = DeckIcon.fromId(set.optString("icon"))
        )
        val cards = set.getJSONArray("cards").objects()
        val questions = set.getJSONArray("questions").objects()
        val cardIds = cards.map { it.required("id") }
        val questionIds = questions.map { it.required("id") }
        check(cardIds.distinct().size == cardIds.size && questionIds.distinct().size == questionIds.size) {
            "В наборе повторяются идентификаторы материалов."
        }
        val positions = cardIds.withIndex().associate { it.value to it.index }
        val links = (if (set.has("links")) set.getJSONArray("links").objects() else emptyList()).map { link ->
            val source = positions[link.required("from")]
            val target = positions[link.required("to")]
            check(source != null && target != null && source != target) { "Встречена недопустимая связь карточек." }
            minOf(source, target) to maxOf(source, target)
        }
        check(links.distinct().size == links.size) { "В файле повторяется связь карточек." }
        val verified = mutableSetOf<String>()
        fun attachments(values: List<JSONObject>): Map<Int, File> = buildMap {
            values.forEachIndexed { index, item ->
                val path = item.optional("image")
                if (path.isNotEmpty()) {
                    check(validImagePath(path)) { "Недопустимый путь изображения «$path»." }
                    val image = checkNotNull(images[path]) { "Отсутствует изображение «$path»." }
                    if (verified.add(path)) check(runCatching { photos.validate(image) }.isSuccess) {
                        "Файл «$path» не является допустимым JPEG, PNG или WebP."
                    }
                    put(index, image)
                }
            }
        }
        return ImportedDeck(
            DeckPackage(id, draft.normalized(),
            cards.mapIndexed { index, card ->
                Flashcard(
                    card.required("term"), card.required("definition"),
                    explanation = card.optional("explanation"), note = card.optional("note"),
                    category = card.optional("category"), exchangeId = cardIds[index]
                ).normalized()
            },
            questions.map { value ->
                try {
                    value.importQuestion()
                } catch (error: Exception) {
                    throw IllegalArgumentException("Ошибка в вопросе «${value.optString("text")}». ${error.message.orEmpty()}", error)
                }
            },
            links), attachments(cards), attachments(questions), temp
        )
    }

    fun write(deck: Deck, links: List<CardLink>, output: OutputStream) {
        val cardIds = uniqueIds(deck.preview.cards.map(Flashcard::exchangeId), "card")
        val questionIds = uniqueIds(deck.preview.questions.map(TestQuestion::exchangeId), "question")
        val attachments = mutableMapOf<String, () -> InputStream>()
        fun image(target: PhotoTarget, position: Int, sample: SamplePhoto?): String? {
            val file = photos.file(StudyPhotoSlot(deck.id, target, position))
            val path = "images/${target.name.lowercase()}-$position"
            if (file != null) {
                attachments[path] = { file.inputStream() }
                return path
            }
            if (sample == SamplePhoto.KEYBOARD) {
                attachments["$path.jpg"] = { context.resources.openRawResource(R.raw.sample_keyboard) }
                return "$path.jpg"
            }
            return null
        }
        val cards = deck.preview.cards.mapIndexed { index, card ->
            JSONObject().put("id", cardIds[index]).put("term", card.term).put("definition", card.definition)
                .put("explanation", card.explanation).put("note", card.note).put("category", card.category)
                .put("image", image(PhotoTarget.CARD, deck.cardPosition(index), card.photo))
        }
        val questions = deck.preview.questions.mapIndexed { index, question ->
            question.exportQuestion(questionIds[index]).put("image", image(PhotoTarget.QUESTION, deck.questionPosition(index), question.photo))
        }
        val pairs = links.filter { it.first.deckId == deck.id && it.second.deckId == deck.id }.mapNotNull { link ->
            val from = cardIds.getOrNull(deck.cardIndex(link.first.cardIndex))
            val to = cardIds.getOrNull(deck.cardIndex(link.second.cardIndex))
            if (from == null || to == null) null else JSONObject().put("from", from).put("to", to)
        }
        val set = JSONObject().put("id", deck.exchangeId).put("title", deck.title)
            .put("subject", deck.subjectName).put("topic", deck.topic).put("description", deck.description)
            .put("icon", deck.icon?.id)
            .put("cards", JSONArray(cards)).put("questions", JSONArray(questions)).put("links", JSONArray(pairs))
        val manifest = JSONObject().put("version", "1.0").put("exportedAt", Instant.now().toString()).put("set", set)
        ZipOutputStream(output.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("set.json"))
            zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("images/"))
            zip.closeEntry()
            attachments.forEach { (name, source) ->
                zip.putNextEntry(ZipEntry(name))
                source().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    private fun uniqueIds(stored: List<String>, prefix: String): List<String> {
        val existing = stored.filter(String::isNotEmpty).toMutableSet()
        return stored.mapIndexed { index, id ->
            if (id.isNotEmpty()) id else {
                var candidate = "$prefix-$index"
                while (!existing.add(candidate)) candidate = "$prefix-${UUID.randomUUID()}"
                candidate
            }
        }
    }
}

private fun JSONObject.importQuestion(): TestQuestion {
    val type = QuestionType.valueOf(required("type").uppercase())
    val difficulty = required("difficulty")
    val level = QuestionDifficulty.entries.firstOrNull {
        it.name.equals(difficulty, true) || it.label.equals(difficulty, true)
    } ?: error("Неизвестная сложность.")
    val rawPoints = get("points")
    check(rawPoints is Int && rawPoints in 1..100) { "Баллы должны быть целым числом от 1 до 100." }
    val options: List<String>
    val correct: Set<Int>
    when (type) {
        QuestionType.TEXT -> {
            val accepted = getJSONArray("accepted")
            options = List(accepted.length()) { index ->
                (accepted.get(index) as? String)?.trim() ?: error("Допустимый ответ должен быть строкой.")
            }
            correct = emptySet()
        }
        QuestionType.BOOLEAN -> {
            options = booleanChoices
            correct = setOf(if (bool("correct")) 0 else 1)
        }
        else -> {
            val variants = getJSONArray("options").objects()
            check(variants.map { it.required("id") }.distinct().size == variants.size) {
                "Идентификаторы вариантов ответа повторяются."
            }
            options = variants.map { it.required("text") }
            correct = variants.indices.filter { variants[it].bool("correct") }.toSet()
        }
    }
    return TestQuestion(
        required("text"), options, correct.firstOrNull() ?: -1, optional("explanation"), points = rawPoints,
        difficulty = level, type = type, correctIndices = correct, code = optional("code"), exchangeId = required("id")
    ).normalized()
}

private fun TestQuestion.exportQuestion(id: String): JSONObject {
    val obj = JSONObject().put("id", id).put("text", prompt).put("type", type.name.lowercase())
        .put("difficulty", difficulty.name.lowercase()).put("points", points)
        .put("explanation", explanation).put("code", code)
    when (type) {
        QuestionType.TEXT -> obj.put("accepted", JSONArray(choices))
        QuestionType.BOOLEAN -> obj.put("correct", 0 in correctIndices)
        else -> obj.put("options", JSONArray(choices.mapIndexed { index, text ->
            JSONObject().put("id", "option-$index").put("text", text).put("correct", index in correctIndices)
        }))
    }
    return obj
}

private fun validImagePath(path: String): Boolean = path.startsWith("images/") && '\\' !in path &&
    ':' !in path && path.split('/').all { it.isNotBlank() && it != "." && it != ".." }

private fun JSONArray.objects() = List(length(), ::getJSONObject)
private fun JSONObject.string(name: String): String = get(name) as? String ?: error("Поле «$name» должно быть строкой.")
private fun JSONObject.required(name: String): String = string(name).trim().also {
    check(it.isNotEmpty()) { "Поле «$name» не заполнено." }
}
private fun JSONObject.optional(name: String): String = if (has(name)) string(name).trim() else ""
private fun JSONObject.bool(name: String): Boolean = get(name) as? Boolean ?: error("Поле «$name» должно быть логическим.")

private fun InputStream.readLimitedText(): String = java.io.ByteArrayOutputStream().use {
    copyLimited(it, BytesPerManifest)
    Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(it.toByteArray())).toString()
}

private fun InputStream.copyLimited(to: OutputStream, maximum: Long) {
    val buffer = ByteArray(16 * 1024)
    var size = 0L
    while (true) {
        val count = read(buffer)
        if (count < 0) return
        size += count
        check(size <= maximum) { "Размер файла превышает допустимый." }
        to.write(buffer, 0, count)
    }
}
