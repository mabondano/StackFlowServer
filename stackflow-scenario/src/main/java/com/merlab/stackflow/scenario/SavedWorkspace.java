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
package com.merlab.stackflow.scenario;

import java.time.Instant;
import java.util.Map;

/**
 * A workspace as the user sees it (GSM4.2).
 *
 * @param uiState         state of the screen; {@code null} without one
 * @param objectAvailable {@code false} if the object was deleted or the user may no longer see it
 */
public record SavedWorkspace(long id, String name, String objectType, long objectId, Map<String, Object> uiState,
        boolean objectAvailable, Instant createdAt, Instant updatedAt) {
}
