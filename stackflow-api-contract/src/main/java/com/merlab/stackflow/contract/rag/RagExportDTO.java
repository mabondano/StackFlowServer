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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body and response of {@code POST /rag/runs/{jobId}/export}: saves the answer of a finished RAG job as a dataset
 * or a file, so a pipeline can {@code LOAD} it later (DISENO_REVISION_2 §9). This is the only bridge between
 * PegasusRAG and MerLabCore: they never call each other.
 *
 * <p>The job must be a {@code COMPLETED} {@code RAG_QUERY} or {@code RAG_SCENARIO} (409 otherwise). The server
 * answers {@code 201} with this record and {@code ref} set: {@code dataset:<id>} or {@code file:<id>}, ready for a
 * {@code LOAD} step. In the body, {@code ref} is ignored.</p>
 *
 * <ul>
 *   <li>{@code JSON}: the whole {@code RagResponseDTO};</li>
 *   <li>{@code CSV}: one row per artifact ({@code type}, {@code id}, {@code score}, {@code text}).</li>
 * </ul>
 *
 * <p>A dataset has only numbers. With {@code JSON} the answer itself must be a table of numbers (such as a list of objects);
 * with {@code CSV} it gets the {@code score} of the artifacts. Without them it is 422; a file takes every answer.</p>
 *
 * <p>Example: {@code {"format":"CSV","target":"DATASET","name":"chapter 9 sources","ref":"dataset:14"}}</p>
 *
 * @param format {@code JSON} or {@code CSV}
 * @param target {@code DATASET} or {@code FILE}
 * @param name   name of the new dataset or file, at most 150 characters; optional (made from the job id)
 * @param ref    what was created; only in the response
 */
public record RagExportDTO(
        @NotBlank @Pattern(regexp = "JSON|CSV") String format,
        @NotBlank @Pattern(regexp = "DATASET|FILE") String target,
        @Size(max = 150) String name,
        @Pattern(regexp = "(dataset|file):[1-9][0-9]{0,18}") String ref) {

    /** A request body. */
    public static RagExportDTO request(String format, String target, String name) {
        return new RagExportDTO(format, target, name, null);
    }

    /** The response: the request with what was created. */
    public RagExportDTO created(String createdRef) {
        return new RagExportDTO(format, target, name, createdRef);
    }
}
