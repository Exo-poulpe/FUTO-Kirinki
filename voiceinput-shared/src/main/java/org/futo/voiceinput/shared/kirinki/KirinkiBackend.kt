package org.futo.voiceinput.shared.kirinki

import ai.feanorlabs.kirinki.Core12Language
import ai.feanorlabs.kirinki.KirinkiGlobalTranscriber
import ai.feanorlabs.kirinki.KirinkiRuntimeConfig
import ai.feanorlabs.kirinki.TranscriptMode
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Only the voice-input path is replaced. Predictive typing stays unchanged. */
object KirinkiBackend {
    // A single native inference at a time, even when the user dismisses and
    // immediately reopens the microphone. A canceled coroutine cannot commit
    // text; the blocking SDK call safely winds down before another begins.
    private val nativeMutex = Mutex()

    fun modelDirectory(context: Context) = File(context.filesDir, "kirinki_models/global")
    fun isReady(context: Context) = KirinkiModelInstaller.isModelInstalled(modelDirectory(context))

    fun selectLanguage(languageTags: List<String>): Core12Language? =
        languageTags.mapNotNull { Core12Language.fromCode(it) }.distinct().singleOrNull()

    fun supportsLanguage(tag: String): Boolean = Core12Language.fromCode(tag) != null

    suspend fun transcribe(
        context: Context,
        samples: FloatArray,
        languageTags: List<String>,
        clean: Boolean,
    ): String = withContext(Dispatchers.Default) {
        // Avoid invoking native inference for empty/digital-silence recordings.
        if (samples.isEmpty() || samples.all { it == 0f }) return@withContext ""
        nativeMutex.withLock {
            ensureActive()
            check(isReady(context)) { "Kirinki-Global model not installed" }
            val model = File(modelDirectory(context), KirinkiModelInstaller.MODEL_FILENAME)
            val config = KirinkiRuntimeConfig.keyboardResident5s().copy(verifyChecksum = true)
            // Close every session rather than holding native buffers on an idle
            // IME. mmap plus the OS page cache keeps subsequent opens inexpensive.
            val text = KirinkiGlobalTranscriber(model, config).use { asr ->
                val result = asr.transcribe(
                    samples = samples,
                    language = selectLanguage(languageTags),
                    mode = if (clean) TranscriptMode.CLEAN else TranscriptMode.VERBATIM,
                )
                result.text.trim()
            }
            ensureActive()
            text
        }
    }
}
