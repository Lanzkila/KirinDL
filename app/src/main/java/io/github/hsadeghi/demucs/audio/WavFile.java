// Copyright (c) 2026 Hamidreza Sadeghi
// SPDX-License-Identifier: MIT

package io.github.hsadeghi.demucs.audio;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Memory-mapped RIFF/WAVE reader for PCM 8/16/24/32 and IEEE float 32/64.
 *
 * <p>Other containers are decoded first (for example,
 * {@code ffmpeg -i song.mp3 -ar 44100 -ac 2 song.wav}). Mapping avoids making a second
 * full-size byte-array copy of a long track before decoding its samples to planar floats.
 */
@androidx.annotation.RequiresApi(26)
public final class WavFile {

    private static final long MAX_MAPPED_FILE_BYTES = Integer.MAX_VALUE;

    private WavFile() {
    }

    public static AudioBuffer read(Path path) throws IOException {
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.READ)) {
            long fileBytes = channel.size();
            if (fileBytes < 12) {
                throw new IOException(path + " is not a complete RIFF/WAVE file");
            }
            if (fileBytes > MAX_MAPPED_FILE_BYTES) {
                throw new IOException(
                        "The decoded WAV exceeds the supported 2 GiB memory-mapped file limit");
            }

            ByteBuffer buffer = channel.map(FileChannel.MapMode.READ_ONLY, 0, fileBytes)
                    .order(ByteOrder.LITTLE_ENDIAN);
            if (readTag(buffer) != 0x46464952 /* RIFF */) {
                throw new IOException(path + " is not a RIFF file");
            }
            buffer.getInt(); // RIFF size; the actual channel length remains authoritative.
            if (readTag(buffer) != 0x45564157 /* WAVE */) {
                throw new IOException(path + " is not a WAVE file");
            }

            int formatTag = 0;
            int channels = 0;
            int bits = 0;
            int sampleRate = 0;
            int dataOffset = -1;
            int dataBytes = 0;

            while (buffer.remaining() >= 8) {
                int chunkId = readTag(buffer);
                long unsignedChunkSize = Integer.toUnsignedLong(buffer.getInt());
                if (unsignedChunkSize > buffer.remaining()) {
                    throw new IOException("Truncated WAV chunk in " + path);
                }

                int chunkSize = (int) unsignedChunkSize;
                int chunkStart = buffer.position();
                if (chunkId == 0x20746d66 /* "fmt " */) {
                    if (chunkSize < 16) {
                        throw new IOException("Truncated fmt chunk in " + path);
                    }
                    formatTag = buffer.getShort() & 0xFFFF;
                    channels = buffer.getShort() & 0xFFFF;
                    sampleRate = buffer.getInt();
                    buffer.getInt(); // byte rate
                    buffer.getShort(); // block align
                    bits = buffer.getShort() & 0xFFFF;

                    if (formatTag == 0xFFFE && chunkSize >= 26) {
                        // WAVE_FORMAT_EXTENSIBLE: the subtype's first WORD is the PCM/float tag.
                        formatTag = buffer.getShort(chunkStart + 24) & 0xFFFF;
                    }
                } else if (chunkId == 0x61746164 /* "data" */ && dataOffset < 0) {
                    dataOffset = chunkStart;
                    dataBytes = chunkSize;
                }

                long nextChunkPosition = (long) chunkStart + chunkSize + (chunkSize & 1);
                if (nextChunkPosition > buffer.limit()) {
                    // A final odd-sized chunk may omit its optional pad byte.
                    if ((chunkSize & 1) != 0 && chunkStart + chunkSize == buffer.limit()) {
                        nextChunkPosition = buffer.limit();
                    } else {
                        throw new IOException("Invalid WAV chunk boundary in " + path);
                    }
                }
                buffer.position((int) nextChunkPosition);
            }

            if (dataOffset < 0 || channels < 1 || sampleRate < 1 || bits < 1) {
                throw new IOException("No usable audio format or data chunk in " + path);
            }
            if (formatTag != 1 && formatTag != 3) {
                throw new IOException("Unsupported WAV encoding tag " + formatTag);
            }
            if (formatTag == 3 && bits != 32 && bits != 64) {
                throw new IOException("Unsupported IEEE float width " + bits);
            }
            if (formatTag == 1 && bits != 8 && bits != 16 && bits != 24 && bits != 32) {
                throw new IOException("Unsupported PCM width " + bits);
            }

            int width = bits / 8;
            int frameBytes;
            try {
                frameBytes = Math.multiplyExact(width, channels);
            } catch (ArithmeticException error) {
                throw new IOException("Invalid WAV channel/bit-depth combination", error);
            }
            if (frameBytes <= 0 || dataBytes <= 0 || dataBytes % frameBytes != 0) {
                throw new IOException("WAV data is empty or ends with an incomplete audio frame");
            }

            int frames = dataBytes / frameBytes;
            if (frames > Integer.MAX_VALUE / channels) {
                throw new IOException("WAV is too long for the available planar audio buffer");
            }
            AudioBuffer audio;
            try {
                audio = new AudioBuffer(channels, frames, sampleRate);
            } catch (OutOfMemoryError error) {
                throw new IOException(
                        "Not enough application memory to decode this track for AI separation",
                        error);
            }

            for (int frame = 0; frame < frames; frame++) {
                int frameOffset = dataOffset + frame * frameBytes;
                for (int channelIndex = 0; channelIndex < channels; channelIndex++) {
                    int sampleOffset = frameOffset + channelIndex * width;
                    audio.samples()[channelIndex * frames + frame] =
                            decode(buffer, sampleOffset, bits, formatTag);
                }
            }
            return audio;
        }
    }

    private static float decode(ByteBuffer data, int at, int bits, int formatTag)
            throws IOException {
        if (formatTag == 3) {
            return switch (bits) {
                case 32 -> data.getFloat(at);
                case 64 -> (float) data.getDouble(at);
                default -> throw new IOException("unsupported float width " + bits);
            };
        }
        return switch (bits) {
            case 16 -> data.getShort(at) / 32768.0f;
            case 24 -> {
                int value = (data.get(at) & 0xFF) << 8
                        | (data.get(at + 1) & 0xFF) << 16
                        | data.get(at + 2) << 24;
                yield (value >> 8) / 8388608.0f;
            }
            case 32 -> data.getInt(at) / 2147483648.0f;
            case 8 -> ((data.get(at) & 0xFF) - 128) / 128.0f;
            default -> throw new IOException("unsupported PCM width " + bits);
        };
    }

    private static int readTag(ByteBuffer buffer) {
        return buffer.getInt();
    }
}
