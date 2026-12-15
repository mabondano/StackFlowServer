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
package com.merlab.stackflow.adapter.jakarta.archive;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.archive.ArchiveDTO;
import com.merlab.stackflow.contract.archive.ArchiveExamples;
import com.merlab.stackflow.contract.archive.RollbackDTO;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.scenario.ArchivingService;
import com.merlab.stackflow.scenario.SavedArchive;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.media.SchemaProperty;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** {@code /archives} (G5.3, DA-018): old versions of scenarios and use cases. */
@Path(ApiPaths.Archives.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Archives", description = "Old versions of scenarios and use cases. The server keeps the state before each "
        + "change, the last 50 of each object. A pipeline has versions of its own in /projects/{id}/pipeline/versions.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
public class ArchiveResource {

    private static final String ID = "Id of the version, from GET /archives";

    private final ArchivingService archives;

    @Inject
    public ArchiveResource(ArchivingService archives) {
        this.archives = archives;
    }

    @GET
    @Operation(summary = "List the old versions of an object", description = "The newest first, without their content. Who "
            + "sees the scenario or the use case sees its versions. The list is empty until something is changed.")
    @APIResponse(responseCode = "200", description = "One page, possibly empty",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = ArchiveDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "page", summary = "A scenario after a rollback",
                            value = ArchiveExamples.PAGE)))
    @APIResponse(responseCode = "400", description = "entityType or entityId is missing or wrong",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "filter", summary = "Unknown type",
                            value = ArchiveExamples.ERROR_FILTER)))
    @APIResponse(responseCode = "404", description = "No such scenario or use case for you",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ArchiveExamples.ERROR_NOT_FOUND)))
    public PageDTO<ArchiveDTO> list(
            @Parameter(description = "What it is", schema = @Schema(enumeration = {
                    ArchiveDTO.SCENARIO, ArchiveDTO.USE_CASE}))
            @QueryParam("entityType") @NotNull @Pattern(regexp = ArchiveDTO.ENTITY_TYPE_PATTERN) String entityType,
            @Parameter(description = "Id of the scenario or the use case")
            @QueryParam("entityId") @NotNull @Positive Long entityId,
            @Parameter(description = "Position of the first version, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Versions per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit, @Context SecurityContext security) {
        String name = name(security);
        boolean admin = admin(security);
        SavedArchive.Type type = SavedArchive.Type.valueOf(entityType);
        return new PageDTO<>(archives.list(name, admin, type, entityId, offset, limit).stream().map(ArchiveMapper::toDTO)
                .toList(), archives.count(name, admin, type, entityId), offset, limit);
    }

    @GET
    @Path(ApiPaths.Archives.BY_ID)
    @Operation(summary = "Get an old version", description = "With its content: the fields of the body of PUT "
            + "/scenarios/{id} or PUT /usecases/{id} at that time.")
    @APIResponse(responseCode = "200", description = "The version",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ArchiveDTO.class),
                    examples = @ExampleObject(name = "archive", summary = "A scenario",
                            value = ArchiveExamples.ARCHIVE)))
    @APIResponse(responseCode = "404", description = "No such version, or its object belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ArchiveExamples.ERROR_NOT_FOUND)))
    public ArchiveDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return ArchiveMapper.toDTO(archives.get(name(security), admin(security), id));
    }

    @POST
    @Path(ApiPaths.Archives.ROLLBACK)
    @Operation(summary = "Go back to an old version", description = "The scenario or the use case gets its old content "
            + "again. The state before is kept as a new version, so this can be taken back. The runs stay. Who may "
            + "change the object may do this; the body is optional.")
    @RequestBody(content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = RollbackDTO.class),
            examples = @ExampleObject(name = "reason", summary = "With a reason", value = ArchiveExamples.ROLLBACK)))
    @APIResponse(responseCode = "200", description = "It is back",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RollbackDTO.class),
                    examples = @ExampleObject(name = "back", summary = "backupArchiveId has the state before",
                            value = ArchiveExamples.ROLLED_BACK)))
    @APIResponse(responseCode = "400", description = "The old content does not fit any more; nothing has changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "gone", summary = "Its signal was deleted",
                            value = ArchiveExamples.ERROR_GONE)))
    @APIResponse(responseCode = "403", description = "You see it, but you may not change it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "forbidden", summary = "The scenario of another member",
                            value = ArchiveExamples.ERROR_FORBIDDEN)))
    @APIResponse(responseCode = "404", description = "No such version, or its object belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ArchiveExamples.ERROR_NOT_FOUND)))
    public RollbackDTO rollback(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid RollbackDTO body, @Context SecurityContext security) {
        String reason = body == null ? null : body.reason();
        return ArchiveMapper.toDTO(archives.rollback(name(security), admin(security), id, reason), reason,
                Instant.now().truncatedTo(ChronoUnit.SECONDS));
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
