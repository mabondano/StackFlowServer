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
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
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
import com.merlab.stackflow.adapter.jakarta.filter.CorrelationIds;
import com.merlab.stackflow.adapter.jakarta.job.JobMapper;
import com.merlab.stackflow.application.data.DataImportJobHandler;
import com.merlab.stackflow.application.data.DbConnectionService;
import com.merlab.stackflow.contract.data.DataImportQueryDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.jobs.OrchestratorService;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.UriInfo;
import java.util.LinkedHashMap;
import java.util.Map;
import com.merlab.stackflow.application.data.DbConnectionService.Settings;
import com.merlab.stackflow.contract.data.DbConnectionDTO;
import com.merlab.stackflow.contract.data.DbConnectionTestDTO;
import com.merlab.stackflow.storage.entity.DbConnections;

/**
 * Connections to external databases (F4.2): MariaDB and PostgreSQL, to import query results as datasets. The password
 * is write-only: it is stored encrypted and never given back. You see only your connections; an ADMIN sees all.
 */
@Path(ApiPaths.DbConnections.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Database connections", description = "External MariaDB and PostgreSQL databases. The password is "
        + "write-only: answers only say passwordSet.")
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
public class DbConnectionResource {

    private static final String ID = "Id of the connection, from GET /db-connections";

    private final DbConnectionService connections;
    private final OrchestratorService orchestrator;
    private final JobQueueService jobs;

    @Inject
    public DbConnectionResource(DbConnectionService connections, OrchestratorService orchestrator,
            JobQueueService jobs) {
        this.connections = connections;
        this.orchestrator = orchestrator;
        this.jobs = jobs;
    }

    @GET
    @Operation(summary = "List my database connections", description = "Never with a password; an ADMIN gets all.")
    @APIResponse(responseCode = "200", description = "The connections, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = DbConnectionDTO.class),
                    examples = @ExampleObject(name = "connections", summary = "One connection",
                            value = DataExamples.CONNECTIONS)))
    public List<DbConnectionDTO> list(@Context SecurityContext security) {
        return connections.list(name(security), admin(security)).stream().map(DbConnectionResource::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.DbConnections.BY_ID)
    @Operation(summary = "Get a database connection", description = "Never with a password.")
    @APIResponse(responseCode = "200", description = "The connection",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = DbConnectionDTO.class),
                    examples = @ExampleObject(name = "connection", summary = "A connection",
                            value = DataExamples.CONNECTION)))
    @APIResponse(responseCode = "404", description = "No such connection, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_CONNECTION_NOT_FOUND)))
    public DbConnectionDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return toDTO(connections.get(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a database connection", description = "type MARIADB or POSTGRESQL. The password is "
            + "stored encrypted (AES-GCM) and never given back. Test it with POST /db-connections/{id}/test.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = DbConnectionDTO.class),
            examples = @ExampleObject(name = "demos", summary = "The MariaDB of the MerLabCore demos",
                    value = DataExamples.CONNECTION_CREATE)))
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = DbConnectionDTO.class),
                    examples = @ExampleObject(name = "connection", summary = "A connection",
                            value = DataExamples.CONNECTION)))
    @APIResponse(responseCode = "400", description = "A field is missing or wrong",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "No name",
                            value = DataExamples.ERROR_VALIDATION)))
    @APIResponse(responseCode = "409", description = "The server has no key for the passwords",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noSecret", summary = "stackflow.dbconnections.secret is missing",
                            value = DataExamples.ERROR_NO_SECRET)))
    public Response create(@Valid @NotNull DbConnectionDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(toDTO(connections.create(name(security), settings(body), body.password()))).build();
    }

    @PUT
    @Path(ApiPaths.DbConnections.BY_ID)
    @Operation(summary = "Change a database connection", description = "Without password, the stored one stays.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = DbConnectionDTO.class),
            examples = @ExampleObject(name = "rename", summary = "New name, same password",
                    value = DataExamples.CONNECTION_UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = DbConnectionDTO.class),
                    examples = @ExampleObject(name = "connection", summary = "A connection",
                            value = DataExamples.CONNECTION)))
    @APIResponse(responseCode = "400", description = "A field is missing or wrong",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "No name",
                            value = DataExamples.ERROR_VALIDATION)))
    @APIResponse(responseCode = "404", description = "No such connection, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_CONNECTION_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The server has no key for the passwords",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noSecret", summary = "stackflow.dbconnections.secret is missing",
                            value = DataExamples.ERROR_NO_SECRET)))
    public DbConnectionDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull DbConnectionDTO body, @Context SecurityContext security) {
        return toDTO(connections.update(name(security), admin(security), id, settings(body), body.password()));
    }

    @DELETE
    @Path(ApiPaths.DbConnections.BY_ID)
    @Operation(summary = "Delete a database connection", description = "With its password. Datasets imported "
            + "with it stay.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such connection, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_CONNECTION_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        connections.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @POST
    @Path(ApiPaths.DbConnections.TEST)
    @Operation(summary = "Test a database connection", description = "Opens it once, read-only, and closes it. A "
            + "database that says no is still 200, with success false and its message (never the password). It waits "
            + "at most 5 seconds.")
    @APIResponse(responseCode = "200", description = "What the test found",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = DbConnectionTestDTO.class), examples = {
                        @ExampleObject(name = "connected", summary = "It works", value = DataExamples.CONNECTION_OK),
                        @ExampleObject(name = "refused", summary = "Wrong password",
                                value = DataExamples.CONNECTION_FAILED)}))
    @APIResponse(responseCode = "404", description = "No such connection, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_CONNECTION_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The server has no key for the passwords",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noSecret", summary = "stackflow.dbconnections.secret is missing",
                            value = DataExamples.ERROR_NO_SECRET)))
    public DbConnectionTestDTO test(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        DbConnectionService.TestResult result = connections.test(name(security), admin(security), id);
        return new DbConnectionTestDTO(result.success(), result.message(), result.latencyMs(), result.serverVersion());
    }

    @POST
    @Path(ApiPaths.DbConnections.IMPORT)
    @Operation(summary = "Import the rows of a query as a dataset", description = "Starts a DATA_IMPORT job: the "
            + "answer is 202 with the job, whose result has the id of the dataset. Only SELECT or WITH; the query runs "
            + "read-only, at most 600 seconds, and its rows are read in chunks of 1000. Numbers stay, true and false "
            + "become 1 and 0, dates and times milliseconds since 1970, NULL NaN; a text that is no number stops it.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = DataImportQueryDTO.class),
            examples = @ExampleObject(name = "houses", summary = "The demo table of E32.3",
                    value = DataExamples.QUERY_IMPORT)))
    @APIResponse(responseCode = "202", description = "The job that imports the rows",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "The job", value = DataExamples.IMPORT_JOB)))
    @APIResponse(responseCode = "400", description = "A query that does not start with SELECT or WITH, or a wrong "
            + "field",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "No name",
                            value = DataExamples.ERROR_VALIDATION)))
    @APIResponse(responseCode = "404", description = "No such connection, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_CONNECTION_NOT_FOUND)))
    public Response importQuery(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull DataImportQueryDTO body, @Context SecurityContext security, @Context HttpHeaders headers,
            @Context UriInfo uri) {
        String user = name(security);
        boolean admin = admin(security);
        connections.get(user, admin, id);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(DataImportJobHandler.CONNECTION_ID, id);
        payload.put(DataImportJobHandler.QUERY, body.query());
        payload.put(DataImportJobHandler.DATASET_NAME, body.datasetName().strip());
        payload.put(DataImportJobHandler.MAX_ROWS, body.maxRowsOrDefault());
        JobId job = orchestrator.scheduleJob(JobType.DATA_IMPORT, payload,
                headers.getHeaderString(CorrelationIds.HEADER), user);
        return Response.accepted(JobMapper.toDTO(jobs.get(user, admin, job)))
                .location(uri.getBaseUriBuilder().path(ApiPaths.Jobs.RESOURCE).path(job.toString()).build()).build();
    }

    private static Settings settings(DbConnectionDTO body) {
        return new Settings(body.name(), body.type(), body.host(), body.port(), body.database(), body.user());
    }

    static DbConnectionDTO toDTO(DbConnections connection) {
        return new DbConnectionDTO(connection.getId(), connection.getName(), connection.getType(),
                connection.getHost(), connection.getPort(), connection.getDatabase(), connection.getLogin(), null,
                null, connection.getCreatedAt() == null ? null : connection.getCreatedAt().toString())
                .withoutPassword(connection.getPasswordEncrypted() != null);
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
