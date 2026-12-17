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
package com.merlab.stackflow.adapter.jakarta.merlynix;

import com.merlab.stackflow.adapter.jakarta.stack.StackMapper;
import com.merlab.stackflow.contract.merlynix.MerlynixProgramDTO;
import com.merlab.stackflow.contract.merlynix.MerlynixResultDTO;
import com.merlab.stackflow.pipeline.PipelineOutcome;
import com.merlab.stackflow.pipeline.SavedMerlynix;

/** DTOs of {@code /merlynix}. */
public final class MerlynixMapper {

    private MerlynixMapper() {
    }

    public static MerlynixProgramDTO toDTO(SavedMerlynix program) {
        return new MerlynixProgramDTO(program.id(), program.name(), program.description(), program.code(),
                program.inputs(),
                program.params().stream().map(param -> new MerlynixProgramDTO.Param(param.name(), param.required()))
                        .toList(), program.outputs(),
                program.functions().stream().map(function -> new MerlynixProgramDTO.Function(function.name(),
                        function.parameters(), program.name() + "." + function.name())).toList(),
                program.createdBy(), program.createdAt().toString(), program.updatedAt().toString());
    }

    public static MerlynixResultDTO toDTO(PipelineOutcome outcome) {
        return new MerlynixResultDTO(StackMapper.toDTOs(outcome.stack()),
                outcome.alerts().stream().map(alert -> new MerlynixResultDTO.Alert(alert.program(), alert.signal(),
                        alert.message())).toList(),
                outcome.metrics().isEmpty() ? null : outcome.metrics(),
                outcome.saved().isEmpty() ? null : outcome.saved());
    }
}
