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
package com.merlab.stackflow.adapter.jakarta.filter;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Logic of the correlation id, pure Java (rule R8): which id a request gets.
 *
 * <p>A client may send its own {@value #HEADER} so that its logs and ours share the id. It is taken
 * as it is when it is short and harmless (letters, digits, {@code . _ -}, at most 64 characters);
 * otherwise, or when it is missing, the server creates a random UUID. Ids are written to the log, so
 * nothing else (line breaks, spaces, very long text) may get in.</p>
 */
public final class CorrelationIds {

    /** Request and response header. */
    public static final String HEADER = "X-Correlation-Id";

    /** Key of the id in the logging MDC (Revisión 3 §15). */
    public static final String MDC_KEY = "correlationId";

    private static final Pattern ACCEPTED = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    private CorrelationIds() {
    }

    /** The id for a request: the client's one if it is acceptable, otherwise a new UUID. */
    public static String resolve(String fromClient) {
        if (fromClient != null && ACCEPTED.matcher(fromClient).matches()) {
            return fromClient;
        }
        return UUID.randomUUID().toString();
    }
}
