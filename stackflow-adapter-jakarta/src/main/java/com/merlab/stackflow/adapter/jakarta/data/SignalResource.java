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
package com.merlab.stackflow.adapter.jakarta.data;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.application.data.DataService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.data.DataExamples;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import com.merlab.stackflow.contract.data.SignalDTO;
import com.merlab.stackflow.contract.data.SignalDataPageDTO;
import com.merlab.stackflow.contract.data.ImportDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.domain.stack.ElementType;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.UriInfo;

/** Signals (F2.4): metadata, and the values page by page. You see only your signals; an ADMIN sees all. */
@Path(ApiPaths.Signals.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Signals", description = "Stored signals: on the stack as signal:<id>. You see only your signals; an "
        + "ADMIN sees all.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls it",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class SignalResource {

    private static final String ID = "Id of the signal, from GET /signals";

    private final DataService data;
    private final DataImports imports;

    @Inject
    public SignalResource(DataService data, DataImports imports) {
        this.data = data;
        this.imports = imports;
    }

    @GET
    @Operation(summary = "List my signals", description = "Without values; an ADMIN gets all.")
    @APIResponse(responseCode = "200", description = "The signals, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = SignalDTO.class),
                    examples = @ExampleObject(name = "signals", summary = "Two signals", value = DataExamples.SIGNALS)))
    public List<SignalDTO> list(@Context SecurityContext security) {
        return data.signals(name(security), admin(security)).stream().map(DataMapper::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.Signals.BY_ID)
    @Operation(summary = "Get a signal", description = "Without values: they come from GET /signals/{id}/data.")
    @APIResponse(responseCode = "200", description = "The signal",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SignalDTO.class),
                    examples = @ExampleObject(name = "signal", summary = "A signal", value = DataExamples.SIGNAL)))
    @APIResponse(responseCode = "404", description = "No such signal, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_SIGNAL_NOT_FOUND)))
    public SignalDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return DataMapper.toDTO(data.signal(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a signal",
            description = "Without values: they come from an import or from the stack (save). id, length and "
                    + "createdAt are ignored.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = SignalDTO.class),
            examples = @ExampleObject(name = "voice", summary = "A voice recording", value = DataExamples.SIGNAL_CREATE)))
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SignalDTO.class),
                    examples = @ExampleObject(name = "signal", summary = "A signal", value = DataExamples.SIGNAL)))
    @APIResponse(responseCode = "400", description = "No name, or a field too long",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "No name",
                            value = DataExamples.ERROR_VALIDATION)))
    public Response create(@Valid @NotNull SignalDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED).entity(DataMapper.toDTO(data.createSignal(name(security),
                admin(security), body.name(), body.description(), body.projectId(), DataMapper.meta(body)))).build();
    }

    @POST
    @Path(ApiPaths.Signals.IMPORT)
    @Operation(summary = "Import a file as a signal", description = "Upload the file first with POST /files, then give "
            + "its fileId. Formats: WAV, CSV, JSON, HDF5 and IMAGE, and those of the plugins. "
            + "A file of stackflow.data.importJobBytes (16 MiB) or more is imported by a "
            + "DATA_IMPORT job: the answer is 202 with the job, whose result has the id.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ImportDTO.class), examples = {
                @ExampleObject(name = "wav", summary = "One channel of a WAV file", value = DataExamples.IMPORT_WAV),
                @ExampleObject(name = "csv", summary = "One column of a CSV file", value = DataExamples.IMPORT_SIGNAL_CSV),
                @ExampleObject(name = "image", summary = "A picture, gray", value = DataExamples.IMPORT_IMAGE)}))
    @APIResponse(responseCode = "201", description = "Imported",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SignalDTO.class),
                    examples = @ExampleObject(name = "signal", summary = "The new signal", value = DataExamples.SIGNAL)))
    @APIResponse(responseCode = "202", description = "A large file: a DATA_IMPORT job imports it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "The job", value = DataExamples.IMPORT_JOB)))
    @APIResponse(responseCode = "400", description = "A format or option this import does not take",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "format", summary = "Wrong format",
                            value = DataExamples.ERROR_FORMAT)))
    @APIResponse(responseCode = "404", description = "No such file, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown file",
                            value = DataExamples.ERROR_FILE_NOT_FOUND)))
    @APIResponse(responseCode = "422", description = "The engine could not read the file, such as HDF5 tables that "
            + "are not doubles")
    public Response importFile(@Valid @NotNull ImportDTO body, @Context SecurityContext security,
            @Context HttpHeaders headers, @Context UriInfo uri) {
        return imports.start(body, ElementType.SIGNAL, security, headers, uri, ApiPaths.Signals.RESOURCE,
                id -> DataMapper.toDTO(data.signal(name(security), admin(security), id)));
    }

    @PUT
    @Path(ApiPaths.Signals.BY_ID)
    @Operation(summary = "Change a signal", description = "Replaces name, description, project, unit, sampleRate and "
            + "meta; the values stay.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = SignalDTO.class),
            examples = @ExampleObject(name = "update", summary = "New name", value = DataExamples.SIGNAL_UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SignalDTO.class),
                    examples = @ExampleObject(name = "signal", summary = "A signal", value = DataExamples.SIGNAL)))
    @APIResponse(responseCode = "400", description = "No name, or a field too long",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "No name",
                            value = DataExamples.ERROR_VALIDATION)))
    @APIResponse(responseCode = "404", description = "No such signal, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_SIGNAL_NOT_FOUND)))
    public SignalDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull SignalDTO body, @Context SecurityContext security) {
        return DataMapper.toDTO(data.updateSignal(name(security), admin(security), id, body.name(), body.description(),
                body.projectId(), DataMapper.meta(body)));
    }

    @DELETE
    @Path(ApiPaths.Signals.BY_ID)
    @Operation(summary = "Delete a signal", description = "With its values; the groups lose it.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such signal, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_SIGNAL_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        data.deleteSignal(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @GET
    @Path(ApiPaths.Signals.DATA)
    @Operation(summary = "Read the values of a signal", description = "One page: offset is the first value, limit "
            + "at most " + SignalDataPageDTO.MAX_LIMIT + " (default " + SignalDataPageDTO.DEFAULT_LIMIT + ").")
    @APIResponse(responseCode = "200", description = "The page",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SignalDataPageDTO.class),
                    examples = @ExampleObject(name = "page", summary = "Four values", value = DataExamples.SIGNAL_PAGE)))
    @APIResponse(responseCode = "404", description = "No such signal, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_SIGNAL_NOT_FOUND)))
    public SignalDataPageDTO data(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "Index of the first value") @QueryParam("offset") @DefaultValue("0") long offset,
            @Parameter(description = "Most values") @QueryParam("limit")
            @DefaultValue("" + SignalDataPageDTO.DEFAULT_LIMIT) int limit,
            @Context SecurityContext security) {
        Page.check(offset, limit, SignalDataPageDTO.MAX_LIMIT);
        long total = data.signal(name(security), admin(security), id).getLength();
        return new SignalDataPageDTO(id, offset, limit, total,
                data.values(name(security), admin(security), id, offset, limit), null);
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
