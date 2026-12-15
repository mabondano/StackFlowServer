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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.stack.StackElement;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * What one window gave.
 *
 * @param windowStart  position of the first point, or epoch milliseconds
 * @param windowEnd    exclusive, in the same unit
 * @param outputs      the stack at the end, bottom first; {@code null} if it has failed
 * @param errorCode    {@code null} if it has not failed
 */
public record StreamResult(long streamId, long windowIndex, long windowStart, long windowEnd, int pointCount,
        List<StackElement> outputs, Map<String, Double> metrics, String errorCode, String errorMessage,
        Instant producedAt) {
}
