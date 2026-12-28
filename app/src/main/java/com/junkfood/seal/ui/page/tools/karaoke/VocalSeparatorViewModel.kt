package com.junkfood.seal.ui.page.tools.karaoke

import android.content.Context
import android.net.Uri
import android.os.Build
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

class VocalSeparatorViewModel {
    data class UiState(
        val input: com.junkfood.seal.ui.page.tools.mediaconverter.MediaInput? = null,
        val engine: VocalSeparatorEngine = VocalSeparatorEngine.STANDARD,
        val mode: VocalSeparationMode = VocalSeparationMode.INSTRUMENTAL,
        val format: VocalOutputFormat = VocalOutputFormat.WAV,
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
    private var job: Job? = null

    fun setInput(context: Context, uri: Uri) {
        if (state.value.isRunning) return
        mutableState.update {
            it.copy(
                input = KaraokeEngine.describeInput(context, uri),
                outputPath = null,
                errorMessage = null,
                progress = null,
                stage = "Ready",
            )
        }
    }

    fun setEngine(engine: VocalSeparatorEngine) {
        if (state.value.isRunning) return
        if (engine == VocalSeparatorEngine.AI_DEMUCS && Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            mutableState.update {
                it.copy(errorMessage = "AI Demucs requires Android 8.0 or newer.")
            }
            return
        }
        mutableState.update {
            it.copy(engine = engine, outputPath = null, errorMessage = null, progress = null, stage = "Ready")
        }
    }

    fun setMode(mode: VocalSeparationMode) {
        if (state.value.isRunning) return
        mutableState.update { it.copy(mode = mode, outputPath = null, errorMessage = null) }
    }

    fun setFormat(format: VocalOutputFormat) {
        if (state.value.isRunning) return
        mutableState.update { it.copy(format = format, outputPath = null, errorMessage = null) }
    }

    fun start(context: Context) {
        val snapshot = state.value
        val input = snapshot.input ?: return
        if (snapshot.isRunning) return

        job = scope.launch {
            mutableState.update {
                it.copy(
                    isRunning = true,
                    progress = 0f,
                    stage = "Preparing audio",
                    detail = input.name,
                    outputPath = null,
                    errorMessage = null,
                )
            }
            try {
                val onProgress: suspend (KaraokeProgress) -> Unit = { progress ->
                    mutableState.update {
                        it.copy(
                            progress = progress.fraction,
                            stage = progress.stage,
                            detail = progress.detail,
                        )
                    }
                }
                val output = when (snapshot.engine) {
                    VocalSeparatorEngine.STANDARD ->
                        KaraokeEngine.separate(
                            context.applicationContext,
                            input,
                            snapshot.mode,
                            snapshot.format,
                            onProgress,
                        )
                    VocalSeparatorEngine.AI_DEMUCS -> {
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                            throw IllegalStateException("AI Demucs requires Android 8.0 or newer.")
                        }
                        KaraokeEngine.separateWithDemucs(
                            context.applicationContext,
                            input,
                            snapshot.mode,
                            snapshot.format,
                            onProgress,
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
                mutableState.update { it.copy(isRunning = false, progress = null, stage = "Cancelled") }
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
                job = null
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        mutableState.update { it.copy(isRunning = false, progress = null, stage = "Cancelled") }
    }

    fun close() {
        job?.cancel()
        scope.cancel()
    }
}