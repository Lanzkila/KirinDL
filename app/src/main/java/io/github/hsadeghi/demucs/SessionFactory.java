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
public final class SessionFactory {
    public enum Device { AUTO, CPU }

    public static final class Config {
        public Device device = Device.AUTO;
        public int threads = 0;
        public boolean verbose = false;
    }

    public record Opened(OrtSession session, Device device) {}

    private SessionFactory() {}

    public static List<Device> availableDevices() {
        return Collections.singletonList(Device.CPU);
    }

    public static Opened create(Path modelPath, Config config) throws OrtException {
        OrtEnvironment environment = OrtEnvironment.getEnvironment();
        try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            options.setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL);
            options.setInterOpNumThreads(1);
            if (config.threads > 0) {
                options.setIntraOpNumThreads(config.threads);
            }
            if (config.verbose) {
                options.setSessionLogVerbosityLevel(1);
            }

            // OrtSession owns the native resources after it is created. SessionOptions is
            // temporary configuration and must be closed immediately to avoid a native leak.
            OrtSession session = environment.createSession(modelPath.toString(), options);
            return new Opened(session, Device.CPU);
        }
    }
}
