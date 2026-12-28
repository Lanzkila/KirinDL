package com.junkfood.seal.ui.page.tools.karaoke

import android.content.Context
import android.net.Uri
import com.junkfood.seal.ui.page.tools.mediaconverter.MediaInput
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

class KaraokeVideoViewModel {
    data class UiState(
        val audio: MediaInput? = null,
        val background: MediaInput? = null,
        val lyricsText: String = "",
        val lyricsName: String = "",
        val isLoadingLyrics: Boolean = false,
        val isRunning: Boolean = false,
        val progress: Float? = null,
        val stage: String = "Idle",
        val detail: String = "",
        val outputPath: String? = null,
        val errorMessage: String? = null,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutableState = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = mutableState.asStateFlow()

    private var lyricsJob: Job? = null
    private var renderJob: Job? = null
    private var lyricsLoadGeneration = 0L

    fun setAudio(context: Context, uri: Uri) {
        if (state.value.isRunning) return
        mutableState.update {
            it.copy(
                audio = KaraokeEngine.describeInput(context, uri),
                outputPath = null,
                errorMessage = null,
            )
        }
    }

    fun clearAudio() {
        if (state.value.isRunning) return
        mutableState.update {
            it.copy(
                audio = null,
                outputPath = null,
                errorMessage = null,
                progress = null,
                stage = "Idle",
                detail = "",
            )
        }
    }

    fun setBackground(context: Context, uri: Uri) {
        if (state.value.isRunning) return
        mutableState.update {
            it.copy(
                background = KaraokeEngine.describeInput(context, uri),
                outputPath = null,
                errorMessage = null,
            )
        }
    }

    fun clearBackground() {
        if (state.value.isRunning) return
        mutableState.update {
            it.copy(
                background = null,
                outputPath = null,
                errorMessage = null,
            )
        }
    }

    fun clearLyrics() {
        if (state.value.isRunning) return
        lyricsLoadGeneration++
        lyricsJob?.cancel()
        lyricsJob = null
        mutableState.update {
            it.copy(
                lyricsText = "",
                lyricsName = "",
                isLoadingLyrics = false,
                outputPath = null,
                errorMessage = null,
                progress = null,
                stage = "Idle",
                detail = "",
            )
        }
    }

    fun resetSelections() {
        if (state.value.isRunning) return
        lyricsLoadGeneration++
        lyricsJob?.cancel()
        lyricsJob = null
        mutableState.value = UiState()
    }

    fun loadLyrics(context: Context, uri: Uri) {
        if (state.value.isRunning) return
        lyricsJob?.cancel()
        val generation = ++lyricsLoadGeneration
        lyricsJob = scope.launch {
            mutableState.update {
                it.copy(
                    isLoadingLyrics = true,
                    stage = "Loading lyrics",
                    errorMessage = null,
                )
            }
            try {
                val content = KaraokeFileIO.readText(context, uri)
                val document = KaraokeLyrics.parse(content)
                if (generation != lyricsLoadGeneration) return@launch
                mutableState.update {
                    it.copy(
                        lyricsText = KaraokeLyrics.serialize(document),
                        lyricsName = uri.lastPathSegment?.substringAfterLast('/') ?: "Imported LRC",
                        isLoadingLyrics = false,
                        stage = "Ready",
                        detail = "",
                        outputPath = null,
                        errorMessage = null,
                    )
                }
            } catch (_: CancellationException) {
                if (generation == lyricsLoadGeneration) {
                    mutableState.update {
                        it.copy(isLoadingLyrics = false, stage = "Cancelled")
                    }
                }
            } catch (error: Throwable) {
                if (generation == lyricsLoadGeneration) {
                    mutableState.update {
                        it.copy(
                            isLoadingLyrics = false,
                            stage = "Failed",
                            errorMessage = error.message ?: "Unable to read the LRC file",
                        )
                    }
                }
            } finally {
                if (generation == lyricsLoadGeneration) {
                    lyricsJob = null
                }
            }
        }
    }

    fun create(context: Context) {
        val snapshot = state.value
        val audio = snapshot.audio ?: return
        if (snapshot.isRunning || snapshot.isLoadingLyrics) return
        val lyrics = try {
            KaraokeLyrics.parse(snapshot.lyricsText)
        } catch (error: Throwable) {
            mutableState.update {
                it.copy(errorMessage = error.message ?: "Load a valid LRC file first")
            }
            return
        }

        renderJob = scope.launch {
            mutableState.update {
                it.copy(
                    isRunning = true,
                    progress = 0f,
                    stage = "Preparing karaoke video",
                    detail = audio.name,
                    outputPath = null,
                    errorMessage = null,
                )
            }
            try {
                val output = KaraokeEngine.createVideo(
                    context.applicationContext,
                    audio,
                    snapshot.background,
                    lyrics,
                ) { progress ->
                    mutableState.update {
                        it.copy(
                            progress = progress.fraction,
                            stage = progress.stage,
                            detail = progress.detail,
                        )
                    }
                }
                mutableState.update {
                    it.copy(
                        isRunning = false,
                        progress = 1f,
                        stage = "Done",
                        outputPath = output,
                    )
                }
            } catch (_: CancellationException) {
                mutableState.update {
                    it.copy(isRunning = false, progress = null, stage = "Cancelled")
                }
            } catch (error: Throwable) {
                mutableState.update {
                    it.copy(
                        isRunning = false,
                        progress = null,
                        stage = "Failed",
                        errorMessage = error.message ?: error::class.java.simpleName,
                    )
                }
            } finally {
                renderJob = null
            }
        }
    }

    fun cancel() {
        renderJob?.cancel()
        renderJob = null
        mutableState.update {
            it.copy(isRunning = false, progress = null, stage = "Cancelled")
        }
    }

    fun close() {
        lyricsLoadGeneration++
        lyricsJob?.cancel()
        renderJob?.cancel()
        lyricsJob = null
        renderJob = null
        scope.cancel()
    }
}
