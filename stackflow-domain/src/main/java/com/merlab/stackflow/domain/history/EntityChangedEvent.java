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
package com.merlab.stackflow.domain.history;

import java.util.Objects;

/**
 * Somebody changed something (C5.3). The services fire it as a CDI event in the transaction of the change; the history
 * stores it in the same transaction, so there is never one without the other.
 *
 * @param username    name of the user who did it
 * @param entityType  kind of entity, see the constants; {@code null} for an action without one ({@link #LOGIN})
 * @param entityId    id of the entity; may be {@code null}
 * @param action      {@link #CREATE}, {@link #UPDATE}, {@link #DELETE} or {@link #LOGIN}
 * @param description short text for people, never with a password or another secret; may be {@code null}
 */
public record EntityChangedEvent(String username, String entityType, Long entityId, String action,
        String description) {

    public static final String CREATE = "CREATE";
    public static final String UPDATE = "UPDATE";
    public static final String DELETE = "DELETE";
    public static final String LOGIN = "LOGIN";

    public static final String USER = "USER";
    public static final String API_KEY = "API_KEY";
    public static final String PROJECT = "PROJECT";
    public static final String CONFIG = "CONFIG";
    public static final String PLUGIN = "PLUGIN";
    public static final String MERLYNIX = "MERLYNIX";

    public EntityChangedEvent {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(action, "action");
    }
}
