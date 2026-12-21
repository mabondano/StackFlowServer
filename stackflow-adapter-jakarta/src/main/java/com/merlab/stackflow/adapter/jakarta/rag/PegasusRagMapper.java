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
package com.merlab.stackflow.adapter.jakarta.rag;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.rag.ConversationDTO;
import com.merlab.stackflow.contract.rag.ConversationListDTO;
import com.merlab.stackflow.contract.rag.ConversationMessageDTO;
import com.merlab.stackflow.contract.rag.ConversationMessagesDTO;
import com.merlab.stackflow.contract.rag.FactoryCatalogDTO;
import com.merlab.stackflow.contract.rag.FactoryCleanupDTO;
import com.merlab.stackflow.contract.rag.FactoryDeletionDTO;
import com.merlab.stackflow.contract.rag.FactoryDocumentDTO;
import com.merlab.stackflow.contract.rag.FactoryDraftDTO;
import com.merlab.stackflow.contract.rag.FactoryDraftRequestDTO;
import com.merlab.stackflow.contract.rag.FactoryLanguageDTO;
import com.merlab.stackflow.contract.rag.FactoryOperationDTO;
import com.merlab.stackflow.contract.rag.FactoryPublicationDTO;
import com.merlab.stackflow.contract.rag.FactoryPublicationListDTO;
import com.merlab.stackflow.contract.rag.FactoryPublicationRequestDTO;
import com.merlab.stackflow.contract.rag.FactoryReferenceDTO;
import com.merlab.stackflow.contract.rag.FactoryScriptDTO;
import com.merlab.stackflow.contract.rag.FactoryScriptStateDTO;
import com.merlab.stackflow.contract.rag.FactoryStepDTO;
import com.merlab.stackflow.contract.rag.FactoryTemplateDTO;
import com.merlab.stackflow.contract.rag.RagIndexingDTO;
import com.merlab.stackflow.contract.rag.RagRequestDTO;
import com.merlab.stackflow.contract.rag.RagToolDTO;
import com.merlab.stackflow.contract.rag.RagToolListDTO;
import com.merlab.stackflow.contract.rag.RunLogAnalysisDTO;
import com.merlab.stackflow.contract.rag.RunLogDTO;
import com.merlab.stackflow.contract.rag.RunLogEntryDTO;
import com.merlab.stackflow.contract.rag.RunLogListDTO;
import com.merlab.stackflow.contract.rag.UseCaseDTO;
import com.merlab.stackflow.contract.rag.UseCaseListDTO;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.rag.Conversation;
import com.merlab.stackflow.domain.rag.FactoryCatalog;
import com.merlab.stackflow.domain.rag.FactoryDraft;
import com.merlab.stackflow.domain.rag.FactoryPublication;
import com.merlab.stackflow.domain.rag.FactoryPublished;
import com.merlab.stackflow.domain.rag.RagTool;
import com.merlab.stackflow.domain.rag.RagUpload;
import com.merlab.stackflow.domain.rag.RagUseCase;
import com.merlab.stackflow.domain.rag.RunLog;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Converts between PegasusRAG and the JSON of {@code /rag} (J1.3). */
final class PegasusRagMapper {

    /** What is missing is left out of a payload. */
    private static final ObjectMapper JSON =
            new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL);

    private PegasusRagMapper() {
    }

    /** The input of a {@code RAG_QUERY} job. */
    static Map<String, Object> toPayload(RagRequestDTO request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("useCaseId", request.useCaseId());
        payload.put("sessionId", request.sessionId());
        payload.put("userInput", request.userInput());
        if (request.orchestrationMode() != null) {
            payload.put("orchestrationMode", request.orchestrationMode());
        }
        return payload;
    }

    /** The input of a {@code RAG_INDEXING} job. */
    static Map<String, Object> toPayload(RagIndexingDTO indexing) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("collection", indexing.collection());
        payload.put("fileIds", indexing.fileIds());
        payload.put("rebuild", indexing.rebuildOrDefault());
        if (indexing.options() != null) {
            payload.put("options", indexing.options());
        }
        return payload;
    }

    static FactoryCatalogDTO toDTO(FactoryCatalog catalog) {
        return new FactoryCatalogDTO(catalog.publishing(),
                catalog.templates().stream().map(one -> new FactoryTemplateDTO(one.id(), one.family(), one.installed(),
                        one.documents())).toList(),
                catalog.maxSteps(),
                catalog.operations().stream().map(one -> new FactoryOperationDTO(one.id(), one.inputType(),
                        one.outputType(), one.requiredParameters(), one.optionalParameters())).toList(),
                catalog.languages().stream().map(one -> new FactoryLanguageDTO(one.id(), one.label(), one.suffix()))
                        .toList(),
                catalog.scriptTypes());
    }

    static FactoryDraftDTO toDTO(FactoryDraft draft) {
        return new FactoryDraftDTO(draft.id(), draft.publishable(), draft.index(), draft.documents().stream()
                .map(one -> new FactoryDocumentDTO(one.path(), one.sections(), one.warnings(), one.references().stream()
                        .map(link -> new FactoryReferenceDTO(link.href(), link.target(), link.status())).toList()))
                .toList());
    }

    static UseCaseListDTO toUseCases(List<RagUseCase> useCases) {
        return new UseCaseListDTO(useCases.stream().map(useCase -> new UseCaseDTO(useCase.id(), useCase.title(),
                useCase.description(), useCase.type(), useCase.defaultFlow(), useCase.tags(),
                useCase.exampleQuestion())).toList());
    }

    /** The files of a draft: only one of the two lists may be there. */
    static List<RagUpload> toUploads(FactoryDraftRequestDTO body) {
        boolean ids = body.fileIds() != null && !body.fileIds().isEmpty();
        boolean files = body.files() != null && !body.files().isEmpty();
        if (ids == files) {
            throw new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(ids ? "files" : "fileIds",
                    ids ? "must be empty if there are fileIds" : "must not be empty, or give files")));
        }
        return ids ? body.fileIds().stream().map(id -> new RagUpload(id, null)).toList()
                : body.files().stream().map(file -> new RagUpload(file.fileId(), file.path())).toList();
    }

    static ConversationDTO toDTO(Conversation conversation) {
        return new ConversationDTO(conversation.sessionId(), conversation.state() == Conversation.State.FOUND,
                conversation.state() != Conversation.State.MEMORY_NOT_CONFIGURED, conversation.messageCount(),
                conversation.lastActivityEpochMs(), conversation.state().name());
    }

    /** Only an engine with a memory can list its conversations. */
    static ConversationListDTO toConversations(List<Conversation> conversations) {
        return new ConversationListDTO(true, conversations.size(),
                conversations.stream().map(PegasusRagMapper::toDTO).toList());
    }

    static Map<String, Object> toPayload(FactoryPublicationRequestDTO body) {
        return JSON.convertValue(body, new TypeReference<Map<String, Object>>() {
        });
    }

    static List<FactoryPublication.Step> toSteps(List<FactoryStepDTO> recipe) {
        return recipe.stream().map(step -> new FactoryPublication.Step(step.operationId(), step.parameters(),
                step.script() == null ? null : toScript(step.script()))).toList();
    }

    static FactoryPublication.Script toScript(FactoryScriptDTO script) {
        return new FactoryPublication.Script(script.language(), script.name(), script.source(), script.inputType(),
                script.outputType(), script.enableApi(), script.grantEvidence(), script.bindToCorpus());
    }

    static FactoryPublicationListDTO toPublications(List<FactoryPublished.Entry> entries) {
        return new FactoryPublicationListDTO(entries.stream().map(one -> new FactoryPublicationDTO(one.id(), one.title(),
                one.family(), one.status(), one.mode(), one.target())).toList());
    }

    static FactoryDeletionDTO toDTO(FactoryPublished.Deletion deletion) {
        return new FactoryDeletionDTO(deletion.id(), deletion.title(), deletion.revision(), deletion.removes(),
                deletion.keeps());
    }

    static FactoryCleanupDTO toDTO(FactoryPublished.Cleanup cleanup) {
        return new FactoryCleanupDTO(cleanup.status(), cleanup.steps(), cleanup.failedStep());
    }

    static FactoryScriptStateDTO toDTO(FactoryPublished.ScriptState state) {
        return new FactoryScriptStateDTO(state.useCaseId(), state.title(), state.revision(), state.language(),
                state.name(), state.previousRevision(), state.previousLanguage(), state.grants() != null);
    }

    static RagToolListDTO toTools(List<RagTool> tools) {
        return new RagToolListDTO(tools.stream().map(tool -> new RagToolDTO(tool.id(), tool.parameters())).toList());
    }

    static ConversationMessagesDTO toDTO(String sessionId, Conversation.Messages messages) {
        return new ConversationMessagesDTO(sessionId, messages.total(), messages.messages().stream()
                .map(message -> new ConversationMessageDTO(message.index(), message.role(), message.content(),
                        message.createdAtEpochMs())).toList());
    }

    static RunLogListDTO toRunLogs(List<RunLog> logs) {
        return new RunLogListDTO(logs.stream().map(log -> toDTO(log).withoutEntries()).toList());
    }

    static RunLogDTO toDTO(RunLog log) {
        return new RunLogDTO(log.id(), log.flowName(), log.useCaseId(), log.status(), log.startedAt(), log.durationMs(),
                log.entries().stream().map(entry -> new RunLogEntryDTO(entry.seq(), entry.timestamp(), entry.level(),
                        entry.operator(), entry.message())).toList());
    }

    static RunLogAnalysisDTO toDTO(RunLog.Analysis log) {
        return new RunLogAnalysisDTO(log.id(), log.runId(), log.timestamp(), log.useCaseId(), log.sessionId(),
                log.command(), log.status(), log.valid(), log.durationMs(), log.model(), log.guardrailStatus(),
                log.sources(), log.errors());
    }
}
