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
package com.merlab.stackflow.contract.rag;

import java.util.Map;

/**
 * The engine's own checks of an answer, {@link RagResponseDTO#auditResponse()}: validation, security and quality
 * measures.
 *
 * <p>The values come from PegasusRAG's {@code ValidationStatus} and {@code SecurityStatus}, mapped to text by the
 * adapter (group J); the contract does not fix them. {@code quality} holds named measures, e.g. groundedness.</p>
 *
 * <p>Example: {@code {"validation":"PASSED","security":"ALLOWED","quality":{"groundedness":0.91}}}</p>
 *
 * @param validation validation result, e.g. {@code PASSED}; optional
 * @param security   security result, e.g. {@code ALLOWED}; optional
 * @param quality    named quality measures; optional
 */
public record RagAuditDTO(
        String validation,
        String security,
        Map<String, Object> quality) {
}
