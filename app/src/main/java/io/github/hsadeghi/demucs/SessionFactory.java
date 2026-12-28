// Copyright (c) 2026 Hamidreza Sadeghi
// SPDX-License-Identifier: MIT

package io.github.hsadeghi.demucs;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

/** Android CPU-only ONNX Runtime session factory. */
@androidx.annotation.RequiresApi(26)
public final class SessionFactory {
    public enum Device { AUTO, CPU }

    public static final class Config {
        public Device device = Device.AUTO;
        public int threads = 0;
        public boolean verbose = false;
    }

    /**
     * Keeps SessionOptions alive for the full OrtSession lifetime. ONNX Runtime may retain
     * option-owned resources until the session itself is closed.
     */
    public record Opened(
            OrtSession session,
            Device device,
            OrtSession.SessionOptions options
    ) implements AutoCloseable {
        @Override
        public void close() throws OrtException {
            OrtException sessionFailure = null;
            try {
                session.close();
            } catch (OrtException error) {
                sessionFailure = error;
            }

            try {
                options.close();
            } catch (RuntimeException error) {
                if (sessionFailure != null) {
                    sessionFailure.addSuppressed(error);
                } else {
                    throw error;
                }
            }

            if (sessionFailure != null) {
                throw sessionFailure;
            }
        }
    }

    private SessionFactory() {}

    public static List<Device> availableDevices() {
        return Collections.singletonList(Device.CPU);
    }

    public static Opened create(Path modelPath, Config config) throws OrtException {
        OrtEnvironment environment = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions options = new OrtSession.SessionOptions();
        try {
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            options.setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL);
            options.setInterOpNumThreads(1);
            if (config.threads > 0) {
                options.setIntraOpNumThreads(config.threads);
            }
            if (config.verbose) {
                options.setSessionLogVerbosityLevel(1);
            }

            OrtSession session = environment.createSession(modelPath.toString(), options);
            return new Opened(session, Device.CPU, options);
        } catch (OrtException | RuntimeException | Error failure) {
            try {
                options.close();
            } catch (RuntimeException closeFailure) {
                failure.addSuppressed(closeFailure);
            }
            throw failure;
        }
    }
}
