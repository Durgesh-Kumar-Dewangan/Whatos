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
    private var ttsInitFinished = false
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
            ttsInitFinished = true
            _state.value = _state.value.copy(
                isTtsReady = false,
                statusMessage = "Android Text-to-Speech unavailable on this device"
            )
        }
    }

    override fun onInit(status: Int) {
        ttsInitFinished = true
        if (status == TextToSpeech.SUCCESS) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val attrs = android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                tts?.setAudioAttributes(attrs)
            }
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

                override fun onError(utteranceId: String?, errorCode: Int) {
                    scope.launch {
                        val failed = currentItem
                        currentItem = null
                        if (failed != null) {
                            recordHistory(failed, "FAILED")
                        }
                        audioRoutingManager.abandonFocus()
                        processNext()
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onError(utteranceId, TextToSpeech.ERROR)
                }
            })

            _state.value = _state.value.copy(
                isTtsReady = true,
                availableLanguages = mergedLocales,
                statusMessage = "Android TTS ready"
            )
            scope.launch {
                if (currentItem == null && pendingQueue.isNotEmpty() && !_state.value.isPaused) {
                    processNext()
                }
            }
        } else {
            _state.value = _state.value.copy(
                isTtsReady = false,
                statusMessage = "Text-to-Speech unavailable (status $status). Enable Speech Services in Android Settings."
            )
            SpeechForegroundService.stop(context)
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

    fun stopAll(stopForegroundService: Boolean = true) {
        scope.launch {
            tts?.stop()
            pendingQueue.clear()
            currentItem = null
            audioRoutingManager.abandonFocus()
            if (stopForegroundService) {
                SpeechForegroundService.stop(context)
            }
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
            SpeechForegroundService.stop(context)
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
            SpeechForegroundService.stop(context)
            return
        }

        val engine = tts
        if (!ttsInitFinished) {
            pendingQueue.addFirst(next)
            _state.value = _state.value.copy(
                isSpeaking = false,
                queueSize = pendingQueue.size,
                statusMessage = "Starting Android voice engine…"
            )
            return
        }
        if (engine == null || !_state.value.isTtsReady) {
            recordHistory(next, "FAILED")
            _state.value = _state.value.copy(
                isSpeaking = false,
                currentTitle = null,
                currentText = null,
                queueSize = pendingQueue.size,
                statusMessage = "Android Text-to-Speech unavailable. Enable Speech Services in Settings."
            )
            SpeechForegroundService.stop(context)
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
            recordHistory(next, "FAILED")
            audioRoutingManager.abandonFocus()
            processNext()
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
