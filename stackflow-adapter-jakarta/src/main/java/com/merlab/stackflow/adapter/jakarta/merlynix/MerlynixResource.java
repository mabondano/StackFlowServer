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
package com.merlab.stackflow.adapter.jakarta.merlynix;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.adapter.jakarta.stack.StackMapper;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.contract.merlynix.MerlynixExamples;
import com.merlab.stackflow.contract.merlynix.MerlynixProgramDTO;
import com.merlab.stackflow.contract.merlynix.MerlynixResultDTO;
import com.merlab.stackflow.contract.merlynix.MerlynixRunDTO;
import com.merlab.stackflow.pipeline.MerlynixService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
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
import java.util.Map;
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

/** {@code /merlynix}: programs of the language Merlynix (N2.3, DA-029). */
@Path(ApiPaths.Merlynix.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Merlynix", description = "The language of the stack: names instead of dup and swap, functions, if, for, while, "
        + "alerts and models. MerLabCore calculates. Every analyst sees every program; only its creator and an ADMIN change "
        + "one.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Without the role ANALYST, or somebody else's program",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "notYours", summary = "Not yours",
                        value = MerlynixExamples.ERROR_NOT_YOURS)))
public class MerlynixResource {

    private static final String ID = "Id of the program, from GET /merlynix/programs";

    private final MerlynixService merlynix;

    @Inject
    public MerlynixResource(MerlynixService merlynix) {
        this.merlynix = merlynix;
    }

    @GET
    @Path(ApiPaths.Merlynix.PROGRAMS)
    @Operation(summary = "List the programs", description = "Of all users, ordered by id.")
    @APIResponse(responseCode = "200", description = "One page of the programs, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = MerlynixProgramDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "programs", summary = "One program", value = MerlynixExamples.PAGE)))
    public PageDTO<MerlynixProgramDTO> list(@Parameter(description = "Position of the first program, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Programs per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit) {
        return new PageDTO<>(merlynix.list(offset, limit).stream().map(MerlynixMapper::toDTO).toList(), merlynix.count(),
                offset, limit);
    }

    @GET
    @Path(ApiPaths.Merlynix.PROGRAM)
    @Operation(summary = "Get a program", description = "With its text, and what it needs and gives.")
    @APIResponse(responseCode = "200", description = "The program",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MerlynixProgramDTO.class),
                    examples = @ExampleObject(name = "program", summary = "Only functions",
                            value = MerlynixExamples.PROGRAM)))
    @APIResponse(responseCode = "404", description = "No such program",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = MerlynixExamples.ERROR_NOT_FOUND)))
    public MerlynixProgramDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id) {
        return MerlynixMapper.toDTO(merlynix.get(id));
    }

    @POST
    @Path(ApiPaths.Merlynix.PROGRAMS)
    @Operation(summary = "Save a program", description = "Checks it without calculating: names, operations, how many values "
            + "each one takes, algorithms. Then a step MERLYNIX of a pipeline can use it as program:3, and its functions are "
            + "operations such as averages.smooth.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = MerlynixProgramDTO.class),
            examples = {
                @ExampleObject(name = "twoMeans", summary = "Two means and two alerts", value = MerlynixExamples.CREATE),
                @ExampleObject(name = "functions", summary = "Functions for other programs",
                        value = MerlynixExamples.CREATE_FUNCTIONS)}))
    @APIResponse(responseCode = "201", description = "Saved",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MerlynixProgramDTO.class),
                    examples = @ExampleObject(name = "program", summary = "Only functions",
                            value = MerlynixExamples.PROGRAM)))
    @APIResponse(responseCode = "400", description = "The program is wrong; each detail has its line and column",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "syntax", summary = "A comma is missing",
                            value = MerlynixExamples.ERROR_CODE)))
    @APIResponse(responseCode = "409", description = "The name is taken",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "name", summary = "Another program has this name",
                            value = MerlynixExamples.ERROR_NAME)))
    public Response create(@Valid @NotNull MerlynixProgramDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED).entity(MerlynixMapper.toDTO(
                merlynix.create(name(security), body.name(), body.description(), body.code()))).build();
    }

    @PUT
    @Path(ApiPaths.Merlynix.PROGRAM)
    @Operation(summary = "Change a program", description = "Replaces everything. A pipeline keeps the text it has copied "
            + "until it is saved again with program:3 and without code. Who uses its functions gets the new ones at once.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = MerlynixProgramDTO.class),
            examples = @ExampleObject(name = "functions", summary = "The mean of three means",
                    value = MerlynixExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MerlynixProgramDTO.class),
                    examples = @ExampleObject(name = "program", summary = "Only functions",
                            value = MerlynixExamples.PROGRAM)))
    @APIResponse(responseCode = "400", description = "The program is wrong; each detail has its line and column",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "syntax", summary = "A comma is missing",
                            value = MerlynixExamples.ERROR_CODE)))
    @APIResponse(responseCode = "404", description = "No such program",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = MerlynixExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The name is taken",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "name", summary = "Another program has this name",
                            value = MerlynixExamples.ERROR_NAME)))
    public MerlynixProgramDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull MerlynixProgramDTO body, @Context SecurityContext security) {
        return MerlynixMapper.toDTO(merlynix.update(name(security), admin(security), id, body.name(), body.description(),
                body.code()));
    }

    @DELETE
    @Path(ApiPaths.Merlynix.PROGRAM)
    @Operation(summary = "Delete a program", description = "Its functions are no operations any more. Pipelines that have "
            + "copied its text go on.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such program",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = MerlynixExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        merlynix.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @POST
    @Path(ApiPaths.Merlynix.RUN)
    @Operation(summary = "Run a program at once", description = "Waits for the result, at most 60 seconds; a longer one "
            + "belongs into the pipeline of a project, which runs as a job. Alerts are only told here; those of a stream go "
            + "to GET /alerts.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = MerlynixRunDTO.class),
            examples = {
                @ExampleObject(name = "twoMeans", summary = "The fast mean passes the slow one",
                        value = MerlynixExamples.RUN),
                @ExampleObject(name = "loop", summary = "Looks for the best length with for and if",
                        value = MerlynixExamples.RUN_LOOP),
                @ExampleObject(name = "algorithm", summary = "A forecast with ARIMA",
                        value = MerlynixExamples.RUN_ALGORITHM),
                @ExampleObject(name = "saved", summary = "A saved program and a stored signal; write your own ids",
                        value = MerlynixExamples.RUN_SAVED)}))
    @APIResponse(responseCode = "200", description = "What it gives",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MerlynixResultDTO.class),
                    examples = @ExampleObject(name = "result", summary = "A crossing",
                            value = MerlynixExamples.RESULT)))
    @APIResponse(responseCode = "400", description = "The program is wrong; each detail has its line and column",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "syntax", summary = "A comma is missing",
                            value = MerlynixExamples.ERROR_CODE)))
    @APIResponse(responseCode = "404", description = "No such program",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = MerlynixExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "422", description = "It cannot go on; the message has the line",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "line", summary = "A signal is no number",
                            value = MerlynixExamples.ERROR_LINE)))
    @APIResponse(responseCode = "409", description = "Something is missing, or it needs more than 60 seconds")
    public MerlynixResultDTO run(@Valid @NotNull MerlynixRunDTO body, @Context SecurityContext security) {
        return MerlynixMapper.toDTO(merlynix.run(name(security), admin(security), body.programId(), body.code(),
                StackMapper.toElements("inputs", body.inputs()), body.config() == null ? Map.of() : body.config()));
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
