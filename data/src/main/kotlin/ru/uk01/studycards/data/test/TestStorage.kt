package ru.uk01.studycards.data.test

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import ru.uk01.studycards.domain.library.SamplePhoto
import ru.uk01.studycards.domain.test.ActiveTestRepository
import ru.uk01.studycards.domain.test.GradedAnswer
import ru.uk01.studycards.domain.test.QuestionAnswer
import ru.uk01.studycards.domain.test.QuestionDifficulty
import ru.uk01.studycards.domain.test.QuestionType
import ru.uk01.studycards.domain.test.SessionQuestion
import ru.uk01.studycards.domain.test.TestQuestion
import ru.uk01.studycards.domain.test.TestResult
import ru.uk01.studycards.domain.test.TestSession
import ru.uk01.studycards.domain.test.TestSettings

class LocalActiveTest(context: Context) : ActiveTestRepository {
    private val file = AtomicFile(File(context.filesDir, "active-test.json"))

    override suspend fun load(): TestSession? = withContext(Dispatchers.IO) {
        try {
            JSONObject(file.readFully().toString(Charsets.UTF_8)).testSession()
        } catch (_: FileNotFoundException) {
            null
        }
    }

    override suspend fun save(session: TestSession?) = withContext(Dispatchers.IO) {
        if (session == null) {
            file.delete()
        } else {
            val output = file.startWrite()
            try {
                output.write(session.encode().toString().toByteArray(Charsets.UTF_8))
                file.finishWrite(output)
            } catch (error: Exception) {
                file.failWrite(output)
                throw error
            }
        }
    }
}

internal fun TestQuestion.encodeQuestion(): JSONObject = JSONObject()
    .put("prompt", prompt).put("choices", JSONArray(choices)).put("correct", JSONArray(correctIndices.sorted()))
    .put("explanation", explanation).put("photo", photo?.name).put("points", points)
    .put("difficulty", difficulty.name).put("type", type.name).put("code", code)

internal fun JSONObject.decodeQuestion(): TestQuestion {
    val choices = getJSONArray("choices")
    val correct = getJSONArray("correct").integers().toSet()
    return TestQuestion(
        getString("prompt"), List(choices.length(), choices::getString), correct.firstOrNull() ?: -1,
        getString("explanation"), optString("photo").takeIf(String::isNotEmpty)?.let(SamplePhoto::valueOf),
        getInt("points"), QuestionDifficulty.valueOf(getString("difficulty")),
        QuestionType.valueOf(getString("type")), correct, optString("code")
    )
}

private fun JSONArray.integers(): List<Int> = List(length(), ::getInt)

private fun QuestionAnswer.encode(): JSONObject =
    JSONObject().put("selected", JSONArray(selected.sorted())).put("text", text)

private fun JSONObject.answer(): QuestionAnswer =
    QuestionAnswer(getJSONArray("selected").integers().toSet(), getString("text"))

internal fun TestResult.encode(): JSONObject = JSONObject().put("duration", durationMillis)
    .put("answers", JSONArray(answers.map { answer ->
        JSONObject().put("position", answer.questionIndex)
            .put("question", answer.question.encodeQuestion()).put("answer", answer.answer.encode())
    }))

internal fun JSONObject.testResult(): TestResult {
    val entries = getJSONArray("answers")
    return TestResult(List(entries.length()) { index ->
        val entry = entries.getJSONObject(index)
        GradedAnswer(entry.getInt("position"), entry.getJSONObject("question").decodeQuestion(), entry.getJSONObject("answer").answer())
    }, optLong("duration"))
}

private fun TestSession.encode(): JSONObject = JSONObject()
    .put("id", id).put("deck", deckId).put("title", deckTitle)
    .put("count", settings.count).put("minutes", settings.minutes ?: 0)
    .put("exam", settings.exam)
    .put("shuffleQuestions", settings.shuffleQuestions).put("shuffleAnswers", settings.shuffleAnswers)
    .put("position", position).put("checked", checked).put("elapsed", elapsedMillis)
    .put("finished", finishedAt ?: 0L).put("mistakesOnly", mistakesOnly)
    .put("questions", JSONArray(questions.map {
        JSONObject().put("position", it.position).put("question", it.question.encodeQuestion())
            .put("order", JSONArray(it.optionOrder))
    })).put("answers", JSONArray(answers.map { it.encode() }))

private fun JSONObject.testSession(): TestSession {
    val questions = getJSONArray("questions")
    val answers = getJSONArray("answers")
    return TestSession(
        id = getString("id"), deckId = getLong("deck"), deckTitle = getString("title"),
        settings = TestSettings(
            getInt("count"), getInt("minutes").takeIf { it > 0 },
            getBoolean("shuffleQuestions"), getBoolean("shuffleAnswers"), optBoolean("exam", false)
        ),
        questions = List(questions.length()) { index ->
            val item = questions.getJSONObject(index)
            SessionQuestion(
                item.getInt("position"), item.getJSONObject("question").decodeQuestion(), item.getJSONArray("order").integers()
            )
        },
        answers = List(answers.length()) { answers.getJSONObject(it).answer() },
        position = getInt("position"), checked = getBoolean("checked"), elapsedMillis = getLong("elapsed"),
        finishedAt = getLong("finished").takeIf { it > 0 }, mistakesOnly = getBoolean("mistakesOnly")
    )
}
