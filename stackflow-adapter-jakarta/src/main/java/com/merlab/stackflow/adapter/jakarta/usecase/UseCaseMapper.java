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

import com.merlab.stackflow.contract.usecase.MerLabUseCaseDTO;
import com.merlab.stackflow.contract.usecase.UseCaseOperationDTO;
import com.merlab.stackflow.contract.usecase.UseCaseReferenceDTO;
import com.merlab.stackflow.scenario.SavedUseCase;
import com.merlab.stackflow.scenario.UseCaseContent;
import com.merlab.stackflow.scenario.UseCaseContent.Operation;
import com.merlab.stackflow.scenario.UseCaseContent.Reference;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/** {@code /usecases} (GSM8.3): {@link SavedUseCase} ↔ {@link MerLabUseCaseDTO}. Pure Java (R8). */
public final class UseCaseMapper {

    private UseCaseMapper() {
    }

    /** @param body already validated; the fields that only the server sets are ignored */
    public static UseCaseContent toContent(MerLabUseCaseDTO body) {
        return new UseCaseContent(body.name(), body.description(),
                body.references() == null ? List.of() : body.references().stream()
                        .map(one -> new Reference(one.type(), one.id(), one.role())).toList(),
                body.operations() == null ? List.of() : body.operations().stream()
                        .map(one -> new Operation(one.name(), one.params())).toList(),
                Map.of(), List.of(), null);
    }

    public static MerLabUseCaseDTO toDTO(SavedUseCase useCase) {
        UseCaseContent content = useCase.content();
        return new MerLabUseCaseDTO(useCase.id(), content.name(), content.description(),
                IntStream.range(0, content.references().size()).mapToObj(i -> toDTO(content.references().get(i),
                        useCase.available().get(i))).toList(),
                content.operations().stream().map(one -> new UseCaseOperationDTO(one.name(), one.params())).toList(),
                useCase.createdBy(), useCase.createdAt().toString(), useCase.updatedAt().toString());
    }

    private static UseCaseReferenceDTO toDTO(Reference reference, boolean available) {
        return new UseCaseReferenceDTO(reference.type(), reference.id(), reference.role(), available);
    }
}
