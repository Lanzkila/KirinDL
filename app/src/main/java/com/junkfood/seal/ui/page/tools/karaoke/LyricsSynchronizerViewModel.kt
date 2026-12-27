package com.junkfood.seal.ui.page.tools.karaoke

import android.content.Context
import android.net.Uri
import com.junkfood.seal.ui.page.tools.subtitle.SubtitleFileIO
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
        val outputFormat: LyricsSubtitleFormat = LyricsSubtitleFormat.LRC,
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

    fun setOutputFormat(format: LyricsSubtitleFormat) {
        if (state.value.isBusy) return
        mutableState.update { it.copy(outputFormat = format, message = null, errorMessage = null) }
    }

    fun load(context: Context, uri: Uri) {
        if (state.value.isBusy) return
        job?.cancel()
        job = scope.launch {
            mutableState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
            try {
                val file = KaraokeFileIO.readDocument(context, uri)
                val detectedFormat = LyricsSubtitleCodec.detect(file.displayName, file.text)
                val parsed = LyricsSubtitleCodec.parse(file.text, detectedFormat)
                mutableState.update {
                    it.copy(
                        lyricsText = KaraokeLyrics.serialize(parsed),
                        sourceName = file.displayName,
                        outputFormat = detectedFormat,
                        isBusy = false,
                        message = "Loaded " + parsed.lines.size + " lyric lines from " + detectedFormat.label,
                    )
                }
            } catch (_: CancellationException) {
                mutableState.update { it.copy(isBusy = false) }
            } catch (error: Exception) {
                mutableState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = error.message ?: "Unable to read the lyrics or subtitle file",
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
        } catch (error: Exception) {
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
        } catch (error: Exception) {
            mutableState.update { it.copy(errorMessage = error.message ?: "Unable to shift lyric timing") }
        }
    }

    fun save(context: Context, uri: Uri) {
        if (state.value.isBusy) return
        val currentState = state.value
        val format = currentState.outputFormat
        val formatted = try {
            val document = KaraokeLyrics.parse(currentState.lyricsText)
            LyricsSubtitleCodec.serialize(document, format)
        } catch (error: Exception) {
            mutableState.update {
                it.copy(errorMessage = error.message ?: "The lyrics document is invalid")
            }
            return
        }

        job = scope.launch {
            mutableState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
            try {
                KaraokeFileIO.writeText(context, uri, formatted)
                mutableState.update {
                    it.copy(
                        isBusy = false,
                        message = format.label + " file exported successfully",
                    )
                }
            } catch (_: CancellationException) {
                mutableState.update { it.copy(isBusy = false) }
            } catch (error: Exception) {
                mutableState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = error.message ?: "Unable to save the lyrics or subtitle file",
                    )
                }
            } finally {
                job = null
            }
        }
    }

    fun saveToOutputDirectory(context: Context) {
        if (state.value.isBusy) return
        val currentState = state.value
        val format = currentState.outputFormat
        val formatted = try {
            val document = KaraokeLyrics.parse(currentState.lyricsText)
            LyricsSubtitleCodec.serialize(document, format)
        } catch (error: Exception) {
            mutableState.update {
                it.copy(errorMessage = error.message ?: "The lyrics document is invalid")
            }
            return
        }
        val baseName = currentState.sourceName
            .substringBeforeLast('.', currentState.sourceName)
            .ifBlank { "lyrics" }
        val suggestedName = "$baseName.${format.extension}"

        job = scope.launch {
            mutableState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
            try {
                val output = SubtitleFileIO.writeToOutputDirectory(context, suggestedName, formatted)
                mutableState.update {
                    it.copy(
                        isBusy = false,
                        message = "Saved to ${output.absolutePath}",
                    )
                }
            } catch (_: CancellationException) {
                mutableState.update { it.copy(isBusy = false) }
            } catch (error: Exception) {
                mutableState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = error.message ?: "Unable to export the lyrics file",
                    )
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
