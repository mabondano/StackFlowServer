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
import com.merlab.stackflow.adapter.jakarta.filter.CorrelationIds;
import com.merlab.stackflow.adapter.jakarta.job.JobMapper;
import com.merlab.stackflow.application.rag.PegasusRagService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.rag.FactoryCatalogDTO;
import com.merlab.stackflow.contract.rag.FactoryCleanupDTO;
import com.merlab.stackflow.contract.rag.FactoryDeactivationDTO;
import com.merlab.stackflow.contract.rag.FactoryDeletionDTO;
import com.merlab.stackflow.contract.rag.FactoryDraftDTO;
import com.merlab.stackflow.contract.rag.FactoryDraftRequestDTO;
import com.merlab.stackflow.contract.rag.FactoryPublicationListDTO;
import com.merlab.stackflow.contract.rag.FactoryPublicationRequestDTO;
import com.merlab.stackflow.contract.rag.FactoryRecipeCheckDTO;
import com.merlab.stackflow.contract.rag.FactoryRecipeDTO;
import com.merlab.stackflow.contract.rag.FactoryScriptChangeDTO;
import com.merlab.stackflow.contract.rag.FactoryScriptRollbackDTO;
import com.merlab.stackflow.contract.rag.FactoryScriptStateDTO;
import com.merlab.stackflow.contract.rag.RagExamples;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.jobs.OrchestratorService.StartedJob;
import com.merlab.stackflow.ports.UseCaseFactoryPort;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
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
    private final OrchestratorService orchestrator;
    private final JobQueueService jobs;

    @Inject
    public UseCaseFactoryResource(UseCaseFactoryPort factory, PegasusRagService service, OrchestratorService orchestrator,
            JobQueueService jobs) {
        this.factory = factory;
        this.service = service;
        this.orchestrator = orchestrator;
        this.jobs = jobs;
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
            + "(txt, md, html or pdf) and says what is in them: sections, links and warnings. Nothing is published. "
            + "Give fileIds, or files with a path each to keep their folders. Keep the draftId: "
            + "PegasusRAG has no list of drafts.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = FactoryDraftRequestDTO.class),
            examples = {
                @ExampleObject(name = "manuals", summary = "Two files", value = RagExamples.DRAFT),
                @ExampleObject(name = "folders", summary = "Two files of the same name in two folders",
                        value = RagExamples.DRAFT_FOLDERS)}))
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
                .entity(PegasusRagMapper.toDTO(factory.draft(service.checkUploads(PegasusRagMapper.toUploads(body))))).build();
    }

    @POST
    @Path(ApiPaths.Rag.FACTORY_RECIPE_CHECK)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.VIEWER)
    @Operation(summary = "Check a recipe", description = "Says whether the steps fit together. Nothing is "
            + "published and no script runs.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = FactoryRecipeDTO.class),
            examples = @ExampleObject(name = "report", summary = "The steps of the Research Report",
                        value = RagExamples.RECIPE)))
    @APIResponse(responseCode = "200", description = "Whether it works",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FactoryRecipeCheckDTO.class),
                    examples = {
                        @ExampleObject(name = "valid", summary = "It works", value = RagExamples.RECIPE_CHECKED),
                        @ExampleObject(name = "invalid", summary = "It does not", value = RagExamples.RECIPE_REFUSED)}))
    public FactoryRecipeCheckDTO check(@Valid @NotNull FactoryRecipeDTO body) {
        try {
            factory.checkRecipe(PegasusRagMapper.toSteps(body.recipe()));
            return new FactoryRecipeCheckDTO(true, null);
        } catch (ValidationFailedException e) {
            return new FactoryRecipeCheckDTO(false, e.details().get(0).message());
        }
    }

    @POST
    @Path(ApiPaths.Rag.FACTORY_PUBLICATIONS)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ADMIN)
    @Operation(summary = "Publish a draft", description = "The documents of a draft become a use case: questions about "
            + "them, a recipe of steps of the catalog, or a research report with scripts. You get a job; when it is "
            + "COMPLETED, ask the use case with POST /rag/query. Scripts need Docker where the server runs.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = FactoryPublicationRequestDTO.class),
            examples = {
                @ExampleObject(name = "questions", summary = "Questions about the documents",
                        value = RagExamples.PUBLISH),
                @ExampleObject(name = "recipe", summary = "With a recipe, copied from the Research Report",
                        value = RagExamples.PUBLISH_RECIPE),
                @ExampleObject(name = "script", summary = "A research report with a script",
                        value = RagExamples.PUBLISH_SCRIPT)}))
    @APIResponse(responseCode = "202", description = "The job",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "The job",
                            value = RagExamples.JOB)))
    @APIResponse(responseCode = "400", description = "The recipe does not work; the message says why",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    @APIResponse(responseCode = "409", description = "There is a use case with this id",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public Response publish(@Valid @NotNull FactoryPublicationRequestDTO body, @Context SecurityContext security,
            @Context HttpHeaders headers, @Context UriInfo uri) {
        String user = security.getUserPrincipal().getName();
        StartedJob started = orchestrator.startJob(JobType.RAG_INDEXING, PegasusRagMapper.toPayload(body),
                headers.getHeaderString(CorrelationIds.HEADER), user);
        return Response.accepted(JobMapper.toDTO(jobs.get(user, security.isUserInRole(Roles.ADMIN), started.id())))
                .location(uri.getBaseUriBuilder().path(ApiPaths.Jobs.RESOURCE).path(started.id().toString()).build())
                .build();
    }

    @GET
    @Path(ApiPaths.Rag.FACTORY_PUBLICATIONS)
    @RolesAllowed(Roles.VIEWER)
    @Operation(summary = "The published use cases", description = "Only those made with the UseCase Factory; GET "
            + "/rag/usecases has all.")
    @APIResponse(responseCode = "200", description = "The use cases",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FactoryPublicationListDTO.class),
                    examples = @ExampleObject(name = "publications", summary = "One use case",
                            value = RagExamples.PUBLICATIONS)))
    public FactoryPublicationListDTO publications() {
        return PegasusRagMapper.toPublications(factory.publications());
    }

    @GET
    @Path(ApiPaths.Rag.FACTORY_DELETION)
    @RolesAllowed(Roles.ADMIN)
    @Operation(summary = "What a deletion would remove", description = "Deletes nothing. To delete: read this, then POST "
            + "deactivation with its revision, then POST cleanup.")
    @APIResponse(responseCode = "200", description = "What goes and what stays",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FactoryDeletionDTO.class),
                    examples = @ExampleObject(name = "deletion", summary = "One use case",
                            value = RagExamples.DELETION)))
    @APIResponse(responseCode = "404", description = "No published use case has this id",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public FactoryDeletionDTO deletion(
            @Parameter(description = "Id of the published use case") @PathParam(ApiPaths.Params.USE_CASE_ID)
            String useCaseId) {
        return PegasusRagMapper.toDTO(factory.deletion(useCaseId));
    }

    @POST
    @Path(ApiPaths.Rag.FACTORY_DEACTIVATION)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ADMIN)
    @Operation(summary = "Take a use case out of service", description = "Nobody can ask it any more. Its data stays until "
            + "POST cleanup.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = FactoryDeactivationDTO.class),
            examples = @ExampleObject(name = "confirm", summary = "Id and revision of the deletion",
                        value = RagExamples.DEACTIVATION)))
    @APIResponse(responseCode = "204", description = "It is out of service")
    @APIResponse(responseCode = "400", description = "confirm is not the id",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    @APIResponse(responseCode = "404", description = "No published use case has this id",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    @APIResponse(responseCode = "409", description = "It was changed since; read the deletion again",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public void deactivate(
            @Parameter(description = "Id of the published use case") @PathParam(ApiPaths.Params.USE_CASE_ID)
            String useCaseId,
            @Valid @NotNull FactoryDeactivationDTO body) {
        factory.deactivate(useCaseId, body.confirm(), body.revision());
    }

    @POST
    @Path(ApiPaths.Rag.FACTORY_CLEANUP)
    @RolesAllowed(Roles.ADMIN)
    @Operation(summary = "Remove the data of a use case",
            description = "Only after the deactivation. It cannot be undone. If a "
            + "step fails, repeat it.")
    @APIResponse(responseCode = "200", description = "What was done",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FactoryCleanupDTO.class),
                    examples = @ExampleObject(name = "cleanup", summary = "All is removed",
                            value = RagExamples.CLEANUP)))
    @APIResponse(responseCode = "409", description = "It is still in service, or there is nothing to remove",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public FactoryCleanupDTO cleanup(
            @Parameter(description = "Id of the published use case") @PathParam(ApiPaths.Params.USE_CASE_ID)
            String useCaseId) {
        return PegasusRagMapper.toDTO(factory.cleanup(useCaseId));
    }

    @GET
    @Path(ApiPaths.Rag.FACTORY_SCRIPT)
    @RolesAllowed(Roles.VIEWER)
    @Operation(summary = "The script of a research report", description = "Which script the report uses and which one was "
            + "before.")
    @APIResponse(responseCode = "200", description = "The script",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FactoryScriptStateDTO.class),
                    examples = @ExampleObject(name = "script", summary = "A Python script",
                            value = RagExamples.SCRIPT_STATE)))
    @APIResponse(responseCode = "404", description = "No published research report has this id",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public FactoryScriptStateDTO script(
            @Parameter(description = "Id of the published use case") @PathParam(ApiPaths.Params.USE_CASE_ID)
            String useCaseId) {
        return PegasusRagMapper.toDTO(factory.script(useCaseId));
    }

    @POST
    @Path(ApiPaths.Rag.FACTORY_SCRIPT)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ADMIN)
    @Operation(summary = "Give a research report another script",
            description = "PegasusRAG tries the script in Docker first. The one "
            + "before is kept.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = FactoryScriptChangeDTO.class),
            examples = @ExampleObject(name = "python", summary = "A Python script",
                        value = RagExamples.SCRIPT_CHANGE)))
    @APIResponse(responseCode = "200", description = "The new script is in use",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FactoryScriptStateDTO.class),
                    examples = @ExampleObject(name = "script", summary = "A Python script",
                            value = RagExamples.SCRIPT_STATE)))
    @APIResponse(responseCode = "409", description = "It was changed since; read the script again",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    @APIResponse(responseCode = "422", description = "The script does not work",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public FactoryScriptStateDTO changeScript(
            @Parameter(description = "Id of the published use case") @PathParam(ApiPaths.Params.USE_CASE_ID)
            String useCaseId,
            @Valid @NotNull FactoryScriptChangeDTO body) {
        return PegasusRagMapper.toDTO(factory.changeScript(useCaseId, body.revision(),
                PegasusRagMapper.toScript(body.script())));
    }

    @POST
    @Path(ApiPaths.Rag.FACTORY_SCRIPT_ROLLBACK)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ADMIN)
    @Operation(summary = "Go back to the script before", description = "The script in use and the one before change places.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = FactoryScriptRollbackDTO.class),
            examples = @ExampleObject(name = "back", summary = "The revision in use",
                        value = RagExamples.SCRIPT_ROLLBACK)))
    @APIResponse(responseCode = "200", description = "The script before is in use",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FactoryScriptStateDTO.class),
                    examples = @ExampleObject(name = "script", summary = "A Python script",
                            value = RagExamples.SCRIPT_STATE)))
    @APIResponse(responseCode = "409", description = "There is none before, or it was changed since",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class)))
    public FactoryScriptStateDTO rollbackScript(
            @Parameter(description = "Id of the published use case") @PathParam(ApiPaths.Params.USE_CASE_ID)
            String useCaseId,
            @Valid @NotNull FactoryScriptRollbackDTO body) {
        return PegasusRagMapper.toDTO(factory.changeScript(useCaseId, body.revision(), null));
    }
}
