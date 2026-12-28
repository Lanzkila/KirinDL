package com.junkfood.seal.ui.page.tools.karaoke

import java.io.IOException

/** Selects and mixes Demucs' planar [sources][channels][samples] output into a two-channel stem. */
internal object DemucsStemMixer {
    data class Indices(
        val vocals: Int,
        val accompaniment: List<Int>,
    )

    fun resolveIndices(sourceNames: List<String>): Indices {
        val vocals = sourceNames.indexOfFirst { it.equals("vocals", ignoreCase = true) }
        if (vocals < 0) throw IOException("The Demucs model does not contain a vocals stem")
        val accompaniment = sourceNames.indices.filter { it != vocals }
        if (accompaniment.isEmpty()) {
            throw IOException("The Demucs model does not contain accompaniment stems")
        }
        return Indices(vocals = vocals, accompaniment = accompaniment)
    }

    fun mixBlock(
        block: FloatArray,
        sourceCount: Int,
        channelCount: Int,
        sampleCount: Int,
        indices: Indices,
        mode: VocalSeparationMode,
    ): FloatArray {
        require(sourceCount > 0) { "sourceCount must be positive" }
        require(channelCount == 2) { "Demucs output must be stereo" }
        require(sampleCount > 0) { "sampleCount must be positive" }
        require(block.size >= sourceCount * channelCount * sampleCount) {
            "Demucs returned an incomplete stem buffer"
        }

        val selected = when (mode) {
            VocalSeparationMode.VOCAL_FOCUS -> intArrayOf(indices.vocals)
            VocalSeparationMode.INSTRUMENTAL -> indices.accompaniment.toIntArray()
        }
        val output = FloatArray(channelCount * sampleCount)
        for (channel in 0 until channelCount) {
            val outputBase = channel * sampleCount
            for (source in selected) {
                require(source in 0 until sourceCount) { "Invalid Demucs stem index: $source" }
                val sourceBase = (source * channelCount + channel) * sampleCount
                for (sample in 0 until sampleCount) {
                    output[outputBase + sample] += block[sourceBase + sample]
                }
            }
        }
        return output
    }
}
