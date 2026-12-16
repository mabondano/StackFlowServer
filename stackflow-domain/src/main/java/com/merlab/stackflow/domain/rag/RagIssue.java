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
package com.merlab.stackflow.domain.rag;

import java.util.Objects;

/**
 * A warning or error of the engine while it answered.
 *
 * @param code     code of the engine
 * @param message  text for people
 * @param severity {@code WARNING} or {@code ERROR}
 */
public record RagIssue(String code, String message, String severity) {

    public static final String WARNING = "WARNING";
    public static final String ERROR = "ERROR";

    public RagIssue {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(severity, "severity");
    }
}
