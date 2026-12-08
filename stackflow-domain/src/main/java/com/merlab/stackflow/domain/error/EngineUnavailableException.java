/*
 * Copyright 2026 Merly Abondano
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.merlab.stackflow.domain.error;

import java.util.List;
import java.util.Objects;

/**
 * An engine (MerLabCore, PegasusRAG, ModelForge, ...) cannot be used right now
 * (503 {@code ENGINE_UNAVAILABLE}). The engine name is also sent as the detail {@code engine}.
 */
public class EngineUnavailableException extends StackflowException {

    private static final long serialVersionUID = 1L;

    private final String engine;

    public EngineUnavailableException(String engine, String message, Throwable cause) {
        this(ErrorCode.ENGINE_UNAVAILABLE, engine, message, cause);
    }

    public EngineUnavailableException(String engine, String message) {
        this(engine, message, null);
    }

    protected EngineUnavailableException(ErrorCode code, String engine, String message, Throwable cause) {
        super(code, message, List.of(new ErrorDetail("engine", Objects.requireNonNull(engine, "engine"))), cause);
        this.engine = engine;
    }

    /** Name of the engine, for example {@code pegasus}. */
    public String engine() {
        return engine;
    }
}
