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

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.ComponentHealthDTO;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The examples of {@link RagExamples} fit their classes. */
class RagExamplesTest {

    @Test
    void theExamplesFitTheirClasses() {
        assertValid(fromJson(RagExamples.QUERY, RagRequestDTO.class));
        assertValid(fromJson(RagExamples.QUERY_LIVE, RagRequestDTO.class));
        assertValid(fromJson(RagExamples.QUERY_BIBLE, RagRequestDTO.class));
        assertValid(fromJson(RagExamples.RESPONSE, RagResponseDTO.class));
        assertValid(fromJson(RagExamples.RESPONSE_INVALID, RagResponseDTO.class));
        assertValid(fromJson(RagExamples.JOB, JobDTO.class));
        assertValid(fromJson(RagExamples.USE_CASES, UseCaseListDTO.class));
        assertValid(fromJson(RagExamples.FLOWS, FlowListDTO.class));
        assertValid(fromJson(RagExamples.RELOADED, ComponentHealthDTO.class));
        assertValid(fromJson(RagExamples.INDEXING, RagIndexingDTO.class));
        assertValid(fromJson(RagExamples.CATALOG, FactoryCatalogDTO.class));
        assertValid(fromJson(RagExamples.DRAFT, FactoryDraftRequestDTO.class));
        assertValid(fromJson(RagExamples.DRAFT_FOLDERS, FactoryDraftRequestDTO.class));
        for (String path : List.of("a..b/.c/d e.md", "a.md")) {
            assertValid(draftOf(path));
        }
        for (String path : List.of("", "/a.md", "a//b.md", "a/", "./a.md", "a/../b.md", "..", "a\\b.md", "C:/a.md", "a\nb.md",
                "x".repeat(1025))) {
            assertEquals(Set.of("files[0].path"), violatedFields(draftOf(path)), path);
        }
        assertValid(fromJson(RagExamples.DRAFTED, FactoryDraftDTO.class));
        assertValid(fromJson(RagExamples.PUBLISH, FactoryPublicationRequestDTO.class));
        assertValid(fromJson(RagExamples.PUBLISH_RECIPE, FactoryPublicationRequestDTO.class));
        assertValid(fromJson(RagExamples.PUBLISH_SCRIPT, FactoryPublicationRequestDTO.class));
        assertValid(fromJson(RagExamples.RECIPE, FactoryRecipeDTO.class));
        assertValid(fromJson(RagExamples.RECIPE_CHECKED, FactoryRecipeCheckDTO.class));
        assertValid(fromJson(RagExamples.RECIPE_REFUSED, FactoryRecipeCheckDTO.class));
        assertValid(fromJson(RagExamples.PUBLICATIONS, FactoryPublicationListDTO.class));
        assertValid(fromJson(RagExamples.DELETION, FactoryDeletionDTO.class));
        assertValid(fromJson(RagExamples.DEACTIVATION, FactoryDeactivationDTO.class));
        assertValid(fromJson(RagExamples.CLEANUP, FactoryCleanupDTO.class));
        assertValid(fromJson(RagExamples.SCRIPT_STATE, FactoryScriptStateDTO.class));
        assertValid(fromJson(RagExamples.SCRIPT_CHANGE, FactoryScriptChangeDTO.class));
        assertValid(fromJson(RagExamples.SCRIPT_ROLLBACK, FactoryScriptRollbackDTO.class));
        assertValid(fromJson(RagExamples.TOOLS, RagToolListDTO.class));
        assertValid(fromJson(RagExamples.TOOL_RUN, RagToolRunDTO.class));
        assertValid(fromJson(RagExamples.TOOL_RESULT, RagToolResultDTO.class));
        assertValid(fromJson(RagExamples.QUERY_IMAGE, RagRequestDTO.class));
        assertValid(fromJson(RagExamples.EXPORT_FILE, RagExportDTO.class));
        assertValid(fromJson(RagExamples.EXPORT, RagExportDTO.class));
        assertValid(fromJson(RagExamples.EXPORTED, RagExportDTO.class));
        assertValid(fromJson(RagExamples.CONVERSATIONS, ConversationListDTO.class));
        assertValid(fromJson(RagExamples.CONVERSATION, ConversationDTO.class));
        assertValid(fromJson(RagExamples.CONVERSATION_NO_MEMORY, ConversationDTO.class));
        assertValid(fromJson(RagExamples.MESSAGES, ConversationMessagesDTO.class));
        assertValid(fromJson(RagExamples.RUN_LOGS, RunLogListDTO.class));
        assertValid(fromJson(RagExamples.RUN_LOG, RunLogDTO.class));
        assertValid(fromJson(RagExamples.RUN_LOG_ANALYSIS, RunLogAnalysisDTO.class));
        for (String json : List.of(RagExamples.ERROR_NOT_INSTALLED, RagExamples.ERROR_UNAVAILABLE,
                RagExamples.ERROR_TIMEOUT, RagExamples.ERROR_USE_CASE, RagExamples.ERROR_RUN_LOG,
                RagExamples.ERROR_NO_MEMORY)) {
            assertValid(fromJson(json, ErrorDTO.class));
        }
    }

    private static FactoryDraftRequestDTO draftOf(String path) {
        return new FactoryDraftRequestDTO(null, List.of(new FactoryDraftRequestDTO.FileDTO("7", path)));
    }
}
