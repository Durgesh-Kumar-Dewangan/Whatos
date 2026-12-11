package com.example.service

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.local.AppDatabase
import com.example.data.local.entity.PriorityLevel
import com.example.data.local.entity.SpeechHistoryEntity
import com.example.data.preferences.AppPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

data class SpeechItem(
    val id: String = UUID.randomUUID().toString(),
    val messageId: Long? = null,
    val title: String,
    val text: String,
    val priority: PriorityLevel = PriorityLevel.P2
)

data class SpeechPlaybackState(
    val isTtsReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val currentTitle: String? = null,
    val currentText: String? = null,
    val queueSize: Int = 0,
    val lastSpokenTitle: String? = null,
    val lastSpokenText: String? = null,
    val availableLanguages: List<String> = listOf("en-IN", "en-US", "hi-IN"),
    val routeState: AudioRouteState = AudioRouteState(),
    val statusMessage: String = "Voice engine ready"
)

class SpeechQueueManager(
    private val context: Context,
    private val database: AppDatabase,
    private val preferences: AppPreferencesRepository,
    private val audioRoutingManager: AudioRoutingManager
) : TextToSpeech.OnInitListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tts: TextToSpeech? = null
    private val pendingQueue = ArrayDeque<SpeechItem>()
    private var currentItem: SpeechItem? = null
    private var lastCompletedItem: SpeechItem? = null

    private val _state = MutableStateFlow(
        SpeechPlaybackState(routeState = audioRoutingManager.inspectRoutes())
    )
    val state: StateFlow<SpeechPlaybackState> = _state.asStateFlow()

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext, this)
        }.onFailure {
            _state.value = _state.value.copy(
                isTtsReady = false,
                statusMessage = "TTS initialization unavailable on this device"
            )
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val locales = runCatching {
                tts?.availableLanguages
                    ?.map { it.toLanguageTag() }
                    ?.sorted()
                    ?.distinct()
                    ?.take(15)
            }.getOrNull().orEmpty()

            val mergedLocales = (listOf("en-IN", "en-US", "hi-IN") + locales).distinct()

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    scope.launch {
                        _state.value = _state.value.copy(
                            isSpeaking = true,
                            isPaused = false,
                            statusMessage = "Speaking: ${currentItem?.title.orEmpty()}"
                        )
                    }
                }

                override fun onDone(utteranceId: String?) {
                    scope.launch {
                        val finished = currentItem
                        currentItem = null
                        if (finished != null) {
                            lastCompletedItem = finished
                            recordHistory(finished, "COMPLETED")
                        }
                        audioRoutingManager.abandonFocus()
                        processNext()
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    scope.launch {
                        currentItem = null
                        audioRoutingManager.abandonFocus()
                        processNext()
                    }
                }
            })

            _state.value = _state.value.copy(
                isTtsReady = true,
                availableLanguages = mergedLocales,
                statusMessage = "Android TTS ready"
            )
        } else {
            _state.value = _state.value.copy(
                isTtsReady = false,
                statusMessage = "TTS engine returned status $status"
            )
        }
    }

    fun refreshRoutes() {
        _state.value = _state.value.copy(routeState = audioRoutingManager.inspectRoutes())
    }

    fun enqueue(
        messageId: Long? = null,
        title: String,
        text: String,
        priority: PriorityLevel = PriorityLevel.P2,
        speakImmediatelyIfIdle: Boolean = true
    ) {
        scope.launch {
            val settings = preferences.settingsFlow.first()
            val normalized = if (settings.hinglishNormalization) normalizeForSpeech(text) else text
            val item = SpeechItem(
                messageId = messageId,
                title = title,
                text = normalized,
                priority = priority
            )

            // Insert sorted by priority rank (P0 first) without disrupting active utterance
            val idx = pendingQueue.indexOfFirst { it.priority.rank > item.priority.rank }
            if (idx == -1) pendingQueue.addLast(item) else pendingQueue.add(idx, item)

            _state.value = _state.value.copy(queueSize = pendingQueue.size)

            if (speakImmediatelyIfIdle && currentItem == null && !_state.value.isPaused) {
                processNext()
            }
        }
    }

    fun pause() {
        scope.launch {
            tts?.stop()
            val interrupted = currentItem
            if (interrupted != null) {
                pendingQueue.addFirst(interrupted)
                currentItem = null
            }
            audioRoutingManager.abandonFocus()
            preferences.setSpeechPaused(true)
            _state.value = _state.value.copy(
                isSpeaking = false,
                isPaused = true,
                queueSize = pendingQueue.size,
                statusMessage = "Announcements paused"
            )
        }
    }

    fun resume() {
        scope.launch {
            preferences.setSpeechPaused(false)
            _state.value = _state.value.copy(
                isPaused = false,
                statusMessage = "Resuming speech queue"
            )
            if (currentItem == null) {
                processNext()
            }
        }
    }

    fun skip() {
        scope.launch {
            tts?.stop()
            val skipped = currentItem
            currentItem = null
            if (skipped != null) {
                recordHistory(skipped, "SKIPPED")
            }
            audioRoutingManager.abandonFocus()
            processNext()
        }
    }

    fun repeatLast() {
        val last = lastCompletedItem
        if (last != null) {
            enqueue(
                messageId = last.messageId,
                title = last.title,
                text = last.text,
                priority = PriorityLevel.P1,
                speakImmediatelyIfIdle = true
            )
        } else {
            _state.value = _state.value.copy(statusMessage = "No previous announcement to repeat")
        }
    }

    fun stopAll() {
        scope.launch {
            tts?.stop()
            pendingQueue.clear()
            currentItem = null
            audioRoutingManager.abandonFocus()
            _state.value = _state.value.copy(
                isSpeaking = false,
                currentTitle = null,
                currentText = null,
                queueSize = 0,
                statusMessage = "Queue cleared"
            )
        }
    }

    private suspend fun processNext() {
        val route = audioRoutingManager.inspectRoutes()
        _state.value = _state.value.copy(routeState = route)

        if (_state.value.isPaused) return
        if (route.isCallActive) {
            _state.value = _state.value.copy(
                isSpeaking = false,
                statusMessage = "Paused automatically during active phone call"
            )
            return
        }

        val next = pendingQueue.removeFirstOrNull()
        if (next == null) {
            _state.value = _state.value.copy(
                isSpeaking = false,
                currentTitle = null,
                currentText = null,
                queueSize = 0,
                lastSpokenTitle = lastCompletedItem?.title,
                lastSpokenText = lastCompletedItem?.text,
                statusMessage = "Queue finished"
            )
            return
        }

        val settings = preferences.settingsFlow.first()
        val hasFocus = audioRoutingManager.requestSpeechAudioFocus {
            pause()
        }
        if (!hasFocus) {
            pendingQueue.addFirst(next)
            _state.value = _state.value.copy(
                isSpeaking = false,
                queueSize = pendingQueue.size,
                statusMessage = "Waiting for audio focus"
            )
            return
        }

        currentItem = next
        _state.value = _state.value.copy(
            isSpeaking = true,
            currentTitle = next.title,
            currentText = next.text,
            queueSize = pendingQueue.size,
            statusMessage = "Speaking: ${next.title}"
        )

        val engine = tts
        if (engine != null && _state.value.isTtsReady) {
            engine.setSpeechRate(settings.speechSpeed)
            engine.setPitch(settings.speechPitch)
            val locale = Locale.forLanguageTag(settings.speechLanguage)
            engine.language = locale

            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, next.id)
            }
            val result = engine.speak(next.text, TextToSpeech.QUEUE_FLUSH, params, next.id)
            if (result == TextToSpeech.ERROR) {
                currentItem = null
                recordHistory(next, "INTERRUPTED")
                processNext()
            }
        } else {
            // Headless/emulator fallback: still record spoken state cleanly without crashing
            lastCompletedItem = next
            currentItem = null
            recordHistory(next, "COMPLETED")
            _state.value = _state.value.copy(
                isSpeaking = false,
                lastSpokenTitle = next.title,
                lastSpokenText = next.text,
                statusMessage = "Spoken (TTS service unavailable in container): ${next.title}"
            )
        }
    }

    private fun recordHistory(item: SpeechItem, status: String) {
        val routeLabel = audioRoutingManager.inspectRoutes().activeRouteLabel
        scope.launch(Dispatchers.IO) {
            database.telemetryDao().insertSpeechHistory(
                SpeechHistoryEntity(
                    messageId = item.messageId,
                    title = item.title,
                    spokenText = item.text,
                    outputRoute = routeLabel,
                    status = status
                )
            )
            item.messageId?.let { id ->
                database.messageDao().updateSpeechStatus(
                    messageId = id,
                    status = if (status == "COMPLETED") "SPOKEN" else status
                )
            }
        }
    }

    companion object {
        fun normalizeForSpeech(raw: String): String {
            return raw
                .replace(Regex("\\bmsg\\b", RegexOption.IGNORE_CASE), "message")
                .replace(Regex("\\bplz\\b", RegexOption.IGNORE_CASE), "please")
                .replace(Regex("\\bdept\\b", RegexOption.IGNORE_CASE), "department")
                .replace(Regex("\\bkal\\b", RegexOption.IGNORE_CASE), "tomorrow, kal,")
                .replace(Regex("\\baaj\\b", RegexOption.IGNORE_CASE), "today, aaj,")
                .replace(Regex("\\bbaje\\b", RegexOption.IGNORE_CASE), "o'clock")
                .replace(Regex("\\bpdf\\b", RegexOption.IGNORE_CASE), "P D F")
                .replace(Regex("https?://\\S+"), "a shared web link")
                .trim()
        }
    }
}
