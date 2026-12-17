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
package com.merlab.stackflow.domain.rag;

import java.util.List;
import java.util.Objects;

/**
 * The answer of PegasusRAG, as the engine gave it.
 *
 * @param outcome      how the run ended
 * @param valid        whether the engine accepts its own answer
 * @param useCaseId    use case that answered
 * @param output       the answer; {@code null} if there is none
 * @param outputFormat for example {@code TEXT}; may be {@code null}
 * @param sources      what it used and made
 * @param issues       its warnings and errors
 * @param trace        how it was made; may be {@code null}
 * @param audit        its checks; may be {@code null}
 */
public record RagResult(RagOutcome outcome, boolean valid, String useCaseId, String output, String outputFormat,
        List<RagSource> sources, List<RagIssue> issues, RagTrace trace, RagAudit audit, List<RagDocument> files) {

    public RagResult {
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(useCaseId, "useCaseId");
        sources = sources == null ? List.of() : List.copyOf(sources);
        issues = issues == null ? List.of() : List.copyOf(issues);
        files = files == null ? List.of() : List.copyOf(files);
        if (valid && outcome != RagOutcome.COMPLETED) {
            throw new IllegalArgumentException("Only a completed run has a valid answer");
        }
    }

    /** A result without files. */
    public RagResult(RagOutcome outcome, boolean valid, String useCaseId, String output, String outputFormat,
            List<RagSource> sources, List<RagIssue> issues, RagTrace trace, RagAudit audit) {
        this(outcome, valid, useCaseId, output, outputFormat, sources, issues, trace, audit, null);
    }

    /** The same with other sources, and with files that are not stored yet. */
    public RagResult with(List<RagSource> otherSources, List<RagDocument> otherFiles) {
        return new RagResult(outcome, valid, useCaseId, output, outputFormat, otherSources, issues, trace, audit,
                otherFiles);
    }
}
