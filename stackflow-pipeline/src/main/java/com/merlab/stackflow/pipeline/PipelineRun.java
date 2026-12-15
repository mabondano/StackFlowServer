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

import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import java.util.List;
import java.util.Map;

/**
 * A finished run with everything that tells what was calculated (GSM3.2, DISENO_GSM §5 and §6).
 *
 * @param projectId project of the pipeline
 * @param version   version that ran
 * @param program   its steps
 * @param config    named values it ran with
 * @param data      the stored data it has used, also by {@code LOAD}, in order
 * @param outcome   what came out
 */
public record PipelineRun(long projectId, int version, PipelineDefinition program, Map<String, Object> config,
        List<UsedData> data, PipelineOutcome outcome) {

    /** Stored data with its {@link DataFingerprint}. */
    public record UsedData(String ref, String sha256) {
    }

    public PipelineRun {
        data = List.copyOf(data);
    }
}
