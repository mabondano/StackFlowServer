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
import com.merlab.stackflow.application.rag.PegasusRagService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.rag.FactoryCatalogDTO;
import com.merlab.stackflow.contract.rag.FactoryDraftDTO;
import com.merlab.stackflow.contract.rag.FactoryDraftRequestDTO;
import com.merlab.stackflow.contract.rag.RagExamples;
import com.merlab.stackflow.ports.UseCaseFactoryPort;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** The UseCase Factory of PegasusRAG (J7): {@code /rag/factory}. */
@Path(ApiPaths.Rag.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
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
                examples = {
                    @ExampleObject(name = "notInstalled", summary = "This server has no PegasusRAG",
                            value = RagExamples.ERROR_NOT_INSTALLED),
                    @ExampleObject(name = "unavailable", summary = "The Mac mini is off",
                            value = RagExamples.ERROR_UNAVAILABLE)}))
public class UseCaseFactoryResource {

    private final UseCaseFactoryPort factory;
    private final PegasusRagService service;

    @Inject
    public UseCaseFactoryResource(UseCaseFactoryPort factory, PegasusRagService service) {
        this.factory = factory;
        this.service = service;
    }

    @GET
    @Path(ApiPaths.Rag.FACTORY_CATALOG)
    @RolesAllowed(Roles.VIEWER)
    @Operation(summary = "What a new use case can be made of", description = "Templates, steps of recipes and languages of "
            + "scripts that PegasusRAG has.")
    @APIResponse(responseCode = "200", description = "The catalog",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FactoryCatalogDTO.class),
                    examples = @ExampleObject(name = "catalog", summary = "Some entries", value = RagExamples.CATALOG)))
    public FactoryCatalogDTO catalog() {
        return PegasusRagMapper.toDTO(factory.catalog());
    }

    @POST
    @Path(ApiPaths.Rag.FACTORY_DRAFTS)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ADMIN)
    @Operation(summary = "Analyze documents before you publish them", description = "PegasusRAG reads files of GET /files "
            + "(txt, md, html or pdf) and says what is in them: sections, links and warnings. Nothing is published. Keep "
            + "the draftId: PegasusRAG has no list of drafts.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = FactoryDraftRequestDTO.class),
            examples = @ExampleObject(name = "manuals", summary = "Two files", value = RagExamples.DRAFT)))
    @APIResponse(responseCode = "201", description = "The draft",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FactoryDraftDTO.class),
                    examples = @ExampleObject(name = "draft", summary = "One of two files has no text",
                            value = RagExamples.DRAFTED)))
    @APIResponse(responseCode = "400", description = "An id is no file, or PegasusRAG does not read such a file",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public Response draft(@Valid @NotNull FactoryDraftRequestDTO body) {
        service.requireInstalled();
        return Response.status(Response.Status.CREATED)
                .entity(PegasusRagMapper.toDTO(factory.draft(service.checkFiles(body.fileIds())))).build();
    }
}
