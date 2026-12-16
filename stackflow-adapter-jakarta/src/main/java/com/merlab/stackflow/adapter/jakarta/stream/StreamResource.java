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
package com.merlab.stackflow.adapter.jakarta.stream;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.contract.stream.StreamDTO;
import com.merlab.stackflow.contract.stream.StreamEventBatchDTO;
import com.merlab.stackflow.contract.stream.StreamExamples;
import com.merlab.stackflow.contract.stream.StreamResultDTO;
import com.merlab.stackflow.pipeline.StreamProcessorService;
import com.merlab.stackflow.pipeline.StreamService;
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

/** {@code /streams}: data that keeps coming, cut into windows; each window runs the pipeline of a project (I1.4). */
@Path(ApiPaths.Streams.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Streams", description = "Data that keeps coming, cut into windows; each window runs the pipeline of a project. "
        + "Who sees the project sees its streams. Only its creator and an ADMIN change, start, stop and feed one.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Without the role ANALYST, or somebody else's stream",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "notCreator", summary = "Not yours",
                        value = StreamExamples.ERROR_NOT_CREATOR)))
public class StreamResource {

    private static final String ID = "Id of the stream, from GET /streams or the answer of POST /streams";

    private final StreamService streams;
    private final StreamProcessorService processor;

    @Inject
    public StreamResource(StreamService streams, StreamProcessorService processor) {
        this.streams = streams;
        this.processor = processor;
    }

    @GET
    @Operation(summary = "List the streams", description = "Yours and those of your projects, ordered by id; an ADMIN gets "
            + "all.")
    @APIResponse(responseCode = "200", description = "One page of the streams, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = StreamDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "streams", summary = "One is running", value = StreamExamples.PAGE)))
    public PageDTO<StreamDTO> list(@Parameter(description = "Position of the first stream, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Streams per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit, @Context SecurityContext security) {
        String name = name(security);
        boolean admin = admin(security);
        return new PageDTO<>(streams.list(name, admin, offset, limit).stream().map(StreamMapper::toDTO).toList(),
                streams.count(name, admin), offset, limit);
    }

    @GET
    @Path(ApiPaths.Streams.BY_ID)
    @Operation(summary = "Get a stream", description = "state is CREATED, RUNNING, STOPPED or FAILED; error tells why it "
            + "has failed. droppedPoints counts the points that came too fast or too late.")
    @APIResponse(responseCode = "200", description = "The stream",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StreamDTO.class),
                    examples = @ExampleObject(name = "stream", summary = "It is running", value = StreamExamples.RUNNING)))
    @APIResponse(responseCode = "404", description = "No such stream, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = StreamExamples.ERROR_NOT_FOUND)))
    public StreamDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return StreamMapper.toDTO(streams.get(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a stream", description = "The project needs a saved pipeline; without pipelineVersion the "
            + "stream keeps the version in use now. A point with several values puts one signal for each on the stack; the "
            + "last one lies on top. The stream does nothing before POST /streams/{id}/start. With "
            + "the sourceType FILE, KRAKEN or BINANCE the points come by themselves: source has a fileId from GET /files "
            + "and the columns in values, or a symbol such as EUR/USD. Kraken and Binance are public and need no account; "
            + "the server only reads prices.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = StreamDTO.class),
            examples = {
                @ExampleObject(name = "count", summary = "The last 60 prices, again with each new one; use your project id",
                        value = StreamExamples.CREATE),
                @ExampleObject(name = "time", summary = "Every minute; the points need a timestamp",
                        value = StreamExamples.CREATE_TIME),
                @ExampleObject(name = "kraken", summary = "Live prices of EUR/USD, without an account",
                        value = StreamExamples.CREATE_KRAKEN),
                @ExampleObject(name = "binance", summary = "Live prices of Bitcoin, without an account",
                        value = StreamExamples.CREATE_BINANCE),
                @ExampleObject(name = "file", summary = "A CSV file as if it were live; use your file id",
                        value = StreamExamples.CREATE_FILE)}))
    @APIResponse(responseCode = "201", description = "Created, not started",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StreamDTO.class),
                    examples = @ExampleObject(name = "stream", summary = "Not started yet", value = StreamExamples.STREAM)))
    @APIResponse(responseCode = "400", description = "A field is wrong, or the project has no such pipeline",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noPipeline", summary = "Save the pipeline first",
                            value = StreamExamples.ERROR_NO_PIPELINE)))
    @APIResponse(responseCode = "404", description = "No such project, or you may not see it")
    public Response create(@Valid @NotNull StreamDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED).entity(StreamMapper.toDTO(
                streams.create(name(security), admin(security), StreamMapper.toContent(body)))).build();
    }

    @PUT
    @Path(ApiPaths.Streams.BY_ID)
    @Operation(summary = "Change a stream", description = "Replaces everything; only while it does not run. Without "
            + "pipelineVersion it takes the version in use now. The results stay.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = StreamDTO.class),
            examples = @ExampleObject(name = "count", summary = "A longer window; use your project id",
                    value = StreamExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StreamDTO.class),
                    examples = @ExampleObject(name = "stream", summary = "Not running", value = StreamExamples.STREAM)))
    @APIResponse(responseCode = "400", description = "A field is wrong, or the project has no such pipeline",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noPipeline", summary = "Save the pipeline first",
                            value = StreamExamples.ERROR_NO_PIPELINE)))
    @APIResponse(responseCode = "404", description = "No such stream or project, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = StreamExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "It is running",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "running", summary = "Stop it first",
                            value = StreamExamples.ERROR_RUNNING)))
    public StreamDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull StreamDTO body, @Context SecurityContext security) {
        return StreamMapper.toDTO(
                streams.update(name(security), admin(security), id, StreamMapper.toContent(body)));
    }

    @DELETE
    @Path(ApiPaths.Streams.BY_ID)
    @Operation(summary = "Delete a stream", description = "With its results; only while it does not run. The owner of the "
            + "project may do that, too.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such stream, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = StreamExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "It is running",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "running", summary = "Stop it first",
                            value = StreamExamples.ERROR_RUNNING)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        streams.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @POST
    @Path(ApiPaths.Streams.START)
    @Consumes(MediaType.WILDCARD)
    @Operation(summary = "Start a stream", description = "Without a body. It begins with an empty window, and the numbers "
            + "of the windows go on. After a restart of the server it goes on by itself.")
    @APIResponse(responseCode = "200", description = "It is running",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StreamDTO.class),
                    examples = @ExampleObject(name = "running", summary = "Ready for points",
                            value = StreamExamples.RUNNING)))
    @APIResponse(responseCode = "404", description = "No such stream, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = StreamExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "It is running already, or something is missing",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "missing", summary = "The pipeline needs config.window",
                            value = StreamExamples.ERROR_MISSING)))
    public StreamDTO start(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return StreamMapper.toDTO(processor.start(name(security), admin(security), id));
    }

    @POST
    @Path(ApiPaths.Streams.STOP)
    @Consumes(MediaType.WILDCARD)
    @Operation(summary = "Stop a stream", description = "Without a body. It ends at once: the points that wait and a window "
            + "that is not finished are lost. The results stay.")
    @APIResponse(responseCode = "200", description = "It is stopped",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = StreamDTO.class),
                    examples = @ExampleObject(name = "stopped", summary = "It can be changed now",
                            value = StreamExamples.STOPPED)))
    @APIResponse(responseCode = "404", description = "No such stream, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = StreamExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "It does not run",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notRunning", summary = "Nothing to stop",
                            value = StreamExamples.ERROR_NOT_RUNNING)))
    public StreamDTO stop(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return StreamMapper.toDTO(processor.stop(name(security), admin(security), id));
    }

    @POST
    @Path(ApiPaths.Streams.EVENTS)
    @Operation(summary = "Send points to a stream", description = "Only for a running stream with sourceType REST; an API "
            + "key works, too. The points are taken in this order, all or none, and the answer comes at once: look for the "
            + "results in GET /streams/{id}/results. If they come faster than the server calculates, the oldest ones are "
            + "lost (droppedPoints).")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = StreamEventBatchDTO.class),
            examples = {
                @ExampleObject(name = "count", summary = "Six prices, for a window of points",
                        value = StreamExamples.EVENTS),
                @ExampleObject(name = "time", summary = "With the time, for a window in milliseconds",
                        value = StreamExamples.EVENTS_TIME)}))
    @APIResponse(responseCode = "202", description = "Taken; the windows are calculated now")
    @APIResponse(responseCode = "400", description = "A point is wrong; none was taken",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "timestamp", summary = "Without the time",
                            value = StreamExamples.ERROR_TIMESTAMP)))
    @APIResponse(responseCode = "404", description = "No such stream, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = StreamExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "It does not run, or takes its points from somewhere else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notStarted", summary = "Start it first",
                            value = StreamExamples.ERROR_NOT_STARTED)))
    public Response events(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull StreamEventBatchDTO body, @Context SecurityContext security) {
        streams.checkMaySend(name(security), admin(security), id);
        processor.accept(id, "REST", StreamMapper.toPoints(body));
        return Response.accepted().build();
    }

    @GET
    @Path(ApiPaths.Streams.RESULTS)
    @Operation(summary = "List the results of a stream", description = "One for each window, the newest first. A window "
            + "that has failed has an error instead of outputs. They are kept for retentionDays.")
    @APIResponse(responseCode = "200", description = "One page of the results, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = StreamResultDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "results", summary = "Two windows, the first one failed",
                            value = StreamExamples.RESULTS)))
    @APIResponse(responseCode = "404", description = "No such stream, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = StreamExamples.ERROR_NOT_FOUND)))
    public PageDTO<StreamResultDTO> results(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "Position of the first result, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Results per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit, @Context SecurityContext security) {
        String name = name(security);
        boolean admin = admin(security);
        return new PageDTO<>(streams.results(name, admin, id, offset, limit).stream().map(StreamMapper::toDTO).toList(),
                streams.countResults(name, admin, id), offset, limit);
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
