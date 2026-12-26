package com.junkfood.seal.ui.page.tools.karaoke

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LyricsSynchronizerViewModel {
    data class UiState(
        val lyricsText: String = "",
        val sourceName: String = "",
        val isBusy: Boolean = false,
        val message: String? = null,
        val errorMessage: String? = null,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutableState = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = mutableState.asStateFlow()
    private var job: Job? = null

    fun setDraft(value: String) {
        if (state.value.isBusy) return
        mutableState.update { it.copy(lyricsText = value, message = null, errorMessage = null) }
    }

    fun load(context: Context, uri: Uri) {
        if (state.value.isBusy) return
        job?.cancel()
        job = scope.launch {
            mutableState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
            try {
                val content = KaraokeFileIO.readText(context, uri)
                val parsed = KaraokeLyrics.parse(content)
                mutableState.update {
                    it.copy(
                        lyricsText = KaraokeLyrics.serialize(parsed),
                        sourceName = uri.lastPathSegment?.substringAfterLast('/') ?: "Imported LRC",
                        isBusy = false,
                        message = "Loaded " + parsed.lines.size + " lyric lines",
                    )
                }
            } catch (_: CancellationException) {
                mutableState.update { it.copy(isBusy = false) }
            } catch (error: Throwable) {
                mutableState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = error.message ?: "Unable to read the LRC file",
                    )
                }
            } finally {
                job = null
            }
        }
    }

    fun addLine(timestamp: String, lyric: String) {
        if (state.value.isBusy) return
        if (lyric.isBlank()) {
            mutableState.update { it.copy(errorMessage = "Enter the lyric text first") }
            return
        }
        try {
            val current = state.value.lyricsText.takeIf(String::isNotBlank)
                ?.let(KaraokeLyrics::parse)
                ?: KaraokeLyricsDocument(emptyList(), emptyList())
            val timestampMs = KaraokeLyrics.parseTimestamp(timestamp)
            val updated = current.copy(
                lines = (current.lines + KaraokeLyricLine(timestampMs, lyric.trim()))
                    .sortedBy { it.timestampMs }
            )
            mutableState.update {
                it.copy(
                    lyricsText = KaraokeLyrics.serialize(updated),
                    message = "Lyric line added",
                    errorMessage = null,
                )
            }
        } catch (error: Throwable) {
            mutableState.update { it.copy(errorMessage = error.message ?: "Unable to add lyric line") }
        }
    }

    fun shiftOffset(deltaMs: Long) {
        if (state.value.isBusy || state.value.lyricsText.isBlank()) return
        try {
            val document = KaraokeLyrics.parse(state.value.lyricsText)
            val shifted = KaraokeLyrics.shift(document, deltaMs)
            mutableState.update {
                it.copy(
                    lyricsText = KaraokeLyrics.serialize(shifted),
                    message = "Shifted " + shifted.lines.size + " lyric lines",
                    errorMessage = null,
                )
            }
        } catch (error: Throwable) {
            mutableState.update { it.copy(errorMessage = error.message ?: "Unable to shift lyric timing") }
        }
    }

    fun save(context: Context, uri: Uri) {
        if (state.value.isBusy) return
        val formatted = try {
            KaraokeLyrics.serialize(KaraokeLyrics.parse(state.value.lyricsText))
        } catch (error: Throwable) {
            mutableState.update { it.copy(errorMessage = error.message ?: "The LRC document is invalid") }
            return
        }

        job = scope.launch {
            mutableState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
            try {
                KaraokeFileIO.writeText(context, uri, formatted)
                mutableState.update {
                    it.copy(
                        isBusy = false,
                        sourceName = uri.lastPathSegment?.substringAfterLast('/') ?: "Karaoke lyrics",
                        message = "LRC file exported successfully",
                    )
                }
            } catch (_: CancellationException) {
                mutableState.update { it.copy(isBusy = false) }
            } catch (error: Throwable) {
                mutableState.update {
                    it.copy(isBusy = false, errorMessage = error.message ?: "Unable to save the LRC file")
                }
            } finally {
                job = null
            }
        }
    }

    fun close() {
        job?.cancel()
        scope.cancel()
    }
}