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
package com.merlab.stackflow.storage.dao;

import java.time.Instant;

/**
 * What to look for in the history (C5.4). A part that is {@code null} does not filter.
 *
 * @param entityType kind of entity, e.g. {@code PROJECT}
 * @param username   name of the user who made the change, also of a deleted one
 * @param from       only entries at or after this time
 * @param to         only entries before this time
 */
public record HistoryFilter(String entityType, String username, Instant from, Instant to) {
}
