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
package com.merlab.stackflow.domain.ml;

import java.time.Instant;
import java.util.Objects;

/**
 * Whether ModelForge, on the Mac mini, can be used (DA-023, step H3.3).
 *
 * @param installed whether this server can talk to ModelForge: it has the adapter and knows the address
 * @param reachable whether ModelForge answered
 * @param version   version of ModelForge; {@code null} if it did not answer or did not say
 * @param message   why it cannot be used; {@code null} if it can
 * @param checkedAt when the server asked
 */
public record ForgeStatus(boolean installed, boolean reachable, String version, String message, Instant checkedAt) {

    public ForgeStatus {
        Objects.requireNonNull(checkedAt, "checkedAt");
    }

    public static ForgeStatus notInstalled(String message) {
        return new ForgeStatus(false, false, null, message, Instant.now());
    }
}
