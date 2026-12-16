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

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.rag.ConversationDTO;
import com.merlab.stackflow.contract.rag.ConversationListDTO;
import com.merlab.stackflow.contract.rag.ConversationMessagesDTO;
import com.merlab.stackflow.contract.rag.RagExamples;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** {@code /rag/conversations} (J1.3, DISENO_CLASES_REST §3.9): what PegasusRAG remembers, if it has a memory. */
@Path(ApiPaths.Rag.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.AUDITOR)
@Tag(name = "RAG")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role it needs",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "The role is missing",
                        value = AuthExamples.ERROR_FORBIDDEN)))
@APIResponse(responseCode = "503", description = "PegasusRAG is not installed, or it cannot be used now",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "notInstalled", summary = "This server has no PegasusRAG",
                        value = RagExamples.ERROR_NOT_INSTALLED)))
public class RagConversationResource {

    private static final String SESSION = "The sessionId of the questions";

    private final PegasusRagPort pegasus;

    @Inject
    public RagConversationResource(PegasusRagPort pegasus) {
        this.pegasus = pegasus;
    }

    @GET
    @Path(ApiPaths.Rag.CONVERSATIONS)
    @Operation(summary = "List the conversations", description = "Needs the role AUDITOR.")
    @APIResponse(responseCode = "200", description = "All conversations",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ConversationListDTO.class),
                    examples = @ExampleObject(name = "one", summary = "One conversation",
                            value = RagExamples.CONVERSATIONS)))
    @APIResponse(responseCode = "409", description = "PegasusRAG has no memory that can be listed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noMemory", summary = "No memory",
                            value = RagExamples.ERROR_NO_MEMORY)))
    public ConversationListDTO list() {
        return PegasusRagMapper.toConversations(pegasus.conversations());
    }

    @GET
    @Path(ApiPaths.Rag.CONVERSATION)
    @Operation(summary = "Look at one conversation", description = "Needs the role AUDITOR. An unknown one is no error: "
            + "exists is false.")
    @APIResponse(responseCode = "200", description = "What PegasusRAG knows about it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ConversationDTO.class),
                    examples = {
                        @ExampleObject(name = "found", summary = "It has messages", value = RagExamples.CONVERSATION),
                        @ExampleObject(name = "noMemory", summary = "PegasusRAG has no memory",
                                value = RagExamples.CONVERSATION_NO_MEMORY)}))
    public ConversationDTO get(@Parameter(description = SESSION, example = "first-steps")
            @PathParam(ApiPaths.Params.SESSION_ID) @Size(max = 100) String sessionId) {
        return PegasusRagMapper.toDTO(pegasus.conversation(sessionId));
    }

    @GET
    @Path(ApiPaths.Rag.CONVERSATION_MESSAGES)
    @Operation(summary = "Read its messages", description = "Needs the role AUDITOR. The last ones, oldest first.")
    @APIResponse(responseCode = "200", description = "The messages, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ConversationMessagesDTO.class),
                    examples = @ExampleObject(name = "two", summary = "Question and answer",
                            value = RagExamples.MESSAGES)))
    public ConversationMessagesDTO messages(
            @Parameter(description = SESSION, example = "first-steps")
            @PathParam(ApiPaths.Params.SESSION_ID) @Size(max = 100) String sessionId,
            @Parameter(description = "Most messages to show, 1 to " + ConversationMessagesDTO.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + ConversationMessagesDTO.DEFAULT_LIMIT) @Min(1)
            @Max(ConversationMessagesDTO.MAX_LIMIT) int limit) {
        return PegasusRagMapper.toDTO(sessionId, pegasus.messages(sessionId, limit));
    }

    @DELETE
    @Path(ApiPaths.Rag.CONVERSATION)
    @RolesAllowed(Roles.ADMIN)
    @Operation(summary = "Forget a conversation", description = "Needs the role ADMIN. It cannot be undone.")
    @APIResponse(responseCode = "200", description = "The conversation, now empty",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ConversationDTO.class)))
    @APIResponse(responseCode = "409", description = "PegasusRAG has no memory",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noMemory", summary = "No memory",
                            value = RagExamples.ERROR_NO_MEMORY)))
    public ConversationDTO delete(@Parameter(description = SESSION)
            @PathParam(ApiPaths.Params.SESSION_ID) @Size(max = 100) String sessionId) {
        return PegasusRagMapper.toDTO(pegasus.clearConversation(sessionId));
    }
}
