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
package com.merlab.stackflow.adapter.jakarta.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.usecase.MerLabUseCaseDTO;
import com.merlab.stackflow.contract.usecase.UseCaseOperationDTO;
import com.merlab.stackflow.contract.usecase.UseCaseReferenceDTO;
import com.merlab.stackflow.contract.usecase.UseCaseStepDTO;
import com.merlab.stackflow.scenario.SavedUseCase;
import com.merlab.stackflow.scenario.UseCaseContent;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link UseCaseMapper} (GSM8.3). */
class UseCaseMapperTest {

    private static final Instant NOON = Instant.parse("2026-12-15T12:00:00Z");

    @Test
    void thereAndBack() {
        MerLabUseCaseDTO request = MerLabUseCaseDTO.request("Markets", "Two",
                List.of(UseCaseReferenceDTO.of("PROJECT", 4, "indicators"), UseCaseReferenceDTO.of("SCENARIO", 6, null)),
                List.of(new UseCaseOperationDTO("Compare", Map.of("tolerance", 0.1)),
                        new UseCaseOperationDTO("Tell", null)));
        UseCaseContent content = UseCaseMapper.toContent(request);
        MerLabUseCaseDTO answer = UseCaseMapper.toDTO(new SavedUseCase(2, content, List.of(true, false), List.of(), 1,
                NOON, NOON));
        assertEquals(new MerLabUseCaseDTO(2L, "Markets", "Two",
                List.of(new UseCaseReferenceDTO("PROJECT", 4L, "indicators", true),
                        new UseCaseReferenceDTO("SCENARIO", 6L, null, false)),
                request.operations(), Map.of(), List.of(), null, "READY", List.of(), 1L,
                "2026-12-15T12:00:00Z", "2026-12-15T12:00:00Z"), answer);
        assertEquals(content, UseCaseMapper.toContent(answer), "what GET gives, PUT takes");
    }

    @Test
    void theStepsThereAndBack() {
        List<UseCaseStepDTO> steps = List.of(new UseCaseStepDTO("calm", "SCENARIO", 6L, null, null, null, null),
                new UseCaseStepDTO("wild", "PROJECT", 4L, 3, List.of("calm"), null, null),
                new UseCaseStepDTO("same", "COMPARE", null, null, List.of("calm", "wild"), null,
                        Map.of("tolerance", 0.1)));
        UseCaseContent content = UseCaseMapper.toContent(new MerLabUseCaseDTO(null, "Markets", null, null, null,
                Map.of("k", 3), steps, "wild", "READY", List.of(), null, null, null));
        MerLabUseCaseDTO answer = UseCaseMapper.toDTO(new SavedUseCase(2, content, List.of(), List.of("steps[0].id"), 1,
                NOON, NOON));
        assertEquals(steps, answer.steps());
        assertEquals(Map.of("k", 3), answer.config());
        assertEquals("wild DRAFT [steps[0].id]", answer.output() + " " + answer.status() + " " + answer.missing());
    }

    @Test
    void theListsAreOptional() {
        assertEquals(new UseCaseContent("Idea", null, List.of(), List.of(), Map.of(), List.of(), null),
                UseCaseMapper.toContent(MerLabUseCaseDTO.request("Idea", null, null, null)));
    }
}
