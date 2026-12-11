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
package com.merlab.stackflow.adapter.jakarta.ml;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.adapter.jakarta.filter.CorrelationIds;
import com.merlab.stackflow.adapter.jakarta.job.JobMapper;
import com.merlab.stackflow.application.ml.ExampleJobHandler;
import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.ml.AlgorithmDTO;
import com.merlab.stackflow.contract.ml.AlgorithmExamples;
import com.merlab.stackflow.contract.ml.AlgorithmResultDTO;
import com.merlab.stackflow.contract.ml.AlgorithmRunDTO;
import com.merlab.stackflow.contract.ml.ExampleDTO;
import com.merlab.stackflow.contract.ml.MlExamples;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.jobs.OrchestratorService.StartedJob;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.headers.Header;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.media.SchemaProperty;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * {@code /ml} (E4.3, DISENO_REST_UNIFICADO §5.2): the catalog of MerLabCore. Algorithms and demos are separate lists
 * (DA-008). Thin: {@link MLCoreService} has the lists, {@link OrchestratorService} runs them, {@link AlgorithmMapper}
 * converts. An algorithm runs with the data of the user (E4.9, DA-012).
 */
@Path(ApiPaths.Ml.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.VIEWER)
@Tag(name = "Machine learning", description = "The catalog of MerLabCore: algorithms to use with your data, the classes "
        + "that help them, and demos that show how the library works.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
public class AlgorithmResource {

    private static final String TEXT = "Words that must all appear in the id, name, category or description, such as kmeans; "
            + "empty for all";
    private static final String OFFSET = "Position of the first entry, starting at 0";
    private static final String LIMIT = "Entries per page, 1 to " + PageRequestParams.MAX_LIMIT;
    private static final String STATUS = "(IMPLEMENTED|INFRASTRUCTURE_ONLY|EXPERIMENTAL)?";

    private static final String SYNC = "sync";
    private static final String ASYNC = "async";
    private static final String MODE = "(" + SYNC + "|" + ASYNC + ")?";

    /** How long {@code mode=sync} waits, also for the demos before it; then the answer is the job. */
    private static final Duration SYNC_WAIT = Duration.ofSeconds(30);

    private final MLCoreService mlCore;
    private final OrchestratorService orchestrator;
    private final JobQueueService jobs;

    @Inject
    public AlgorithmResource(MLCoreService mlCore, OrchestratorService orchestrator, JobQueueService jobs) {
        this.mlCore = mlCore;
        this.orchestrator = orchestrator;
        this.jobs = jobs;
    }

    @GET
    @Path(ApiPaths.Ml.ALGORITHMS)
    @Operation(summary = "Search the algorithms",
            description = "The classes of MerLabCore that calculate, such as KMeansProcessor2. "
            + "So far you can look them up; running them with your data comes next.")
    @APIResponse(responseCode = "200", description = "One page of what was found, possibly nothing",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = AlgorithmDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "kmeans", summary = "q=kmeans, limit=1",
                            value = MlExamples.ALGORITHMS)))
    public PageDTO<AlgorithmDTO> algorithms(
            @Parameter(description = TEXT) @QueryParam("q") String q,
            @Parameter(description = "Only this category, such as ml, processor or trainer; empty for all")
            @QueryParam("category") String category,
            @Parameter(description = "Only this state; empty for all", schema = @Schema(enumeration = {
                    "IMPLEMENTED", "INFRASTRUCTURE_ONLY", "EXPERIMENTAL"}))
            @QueryParam("status") @Pattern(regexp = STATUS) String status,
            @Parameter(description = OFFSET) @QueryParam("offset")
            @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = LIMIT) @QueryParam("limit")
            @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT) @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit) {
        return AlgorithmMapper.toPage(mlCore.algorithms(AlgorithmMapper.toQuery(q, category, status)),
                AlgorithmMapper::toDTO, offset, limit);
    }

    @GET
    @Path(ApiPaths.Ml.ALGORITHM)
    @Operation(summary = "Get an algorithm",
            description = "Says what it asks for: how to create it and what it can do. Also finds the classes of "
            + "GET /ml/components.")
    @APIResponse(responseCode = "200", description = "The algorithm",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = AlgorithmDTO.class),
                    examples = @ExampleObject(name = "kmeans", summary = "K-Means", value = MlExamples.K_MEANS)))
    @APIResponse(responseCode = "404", description = "No such class; demos are in GET /ml/examples",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = MlExamples.ERROR_ALGORITHM)))
    public AlgorithmDTO algorithm(@Parameter(description = "Id of the algorithm, from GET /ml/algorithms",
            example = "com.merlab.signals.ml.KMeansProcessor2") @PathParam(ApiPaths.Params.ID) String id) {
        return AlgorithmMapper.toDTO(mlCore.algorithm(id), mlCore.shape(id));
    }

    @POST
    @Path(ApiPaths.Ml.ALGORITHM_RUNS)
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ANALYST)
    @Operation(summary = "Run an algorithm with your data",
            description = "Needs the role ANALYST. First it is created with params, then it does the actions in this "
            + "order. GET /ml/algorithms/{id} lists the names and how to write each value. Choosing an example below "
            + "also puts its id into the field above. With mode=sync you get "
            + "the numbers; with async, or if it takes longer than 30 seconds, you get a job to follow under /jobs.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = AlgorithmRunDTO.class),
            examples = {
                @ExampleObject(name = AlgorithmExamples.K_MEANS_ID, value = AlgorithmExamples.K_MEANS,
                        summary = "KMeansProcessor2: groups points by itself"),
                @ExampleObject(name = AlgorithmExamples.RANDOM_FOREST_ID, value = AlgorithmExamples.RANDOM_FOREST,
                        summary = "RandomForestProcessor: learns two classes and predicts"),
                @ExampleObject(name = AlgorithmExamples.K_NEAREST_ID, value = AlgorithmExamples.K_NEAREST,
                        summary = "KNearestProcessor2: the class of the nearest points"),
                @ExampleObject(name = AlgorithmExamples.RBF_SVM_ID, value = AlgorithmExamples.RBF_SVM,
                        summary = "RBFSVMProcessor: a support vector machine"),
                @ExampleObject(name = AlgorithmExamples.MLP_ID, value = AlgorithmExamples.MLP,
                        summary = "MultiLayerPerceptronProcessor: a network learns XOR, with its error curve"),
                @ExampleObject(name = AlgorithmExamples.LSTM_ID, value = AlgorithmExamples.LSTM,
                        summary = "LSTMProcessor: continues a sequence, with its error curve"),
                @ExampleObject(name = AlgorithmExamples.GRAPH_ID, value = AlgorithmExamples.GRAPH,
                        summary = "GraphSAGENetworkProcessor: a graph, and a trainer with its own values"),
                @ExampleObject(name = AlgorithmExamples.BIG_GAN_ID, value = AlgorithmExamples.BIG_GAN,
                        summary = "BigGANProcessor: created at random, generates a sample"),
                @ExampleObject(name = AlgorithmExamples.MINI_GPT_ID, value = AlgorithmExamples.MINI_GPT,
                        summary = "MiniGPTProcessor: continues a text (not trained)"),
                @ExampleObject(name = AlgorithmExamples.NEURAL_ODE_ID, value = AlgorithmExamples.NEURAL_ODE,
                        summary = "NeuralODEProcessor: a class inside another one"),
                @ExampleObject(name = AlgorithmExamples.APRIORI_ID, value = AlgorithmExamples.APRIORI,
                        summary = "AprioriProcessor: what is bought together"),
                @ExampleObject(name = AlgorithmExamples.MOVING_AVERAGE_ID, value = AlgorithmExamples.MOVING_AVERAGE,
                        summary = "StatisticalProcessor: only a function, the moving average")}))
    @APIResponse(responseCode = "200", description = "mode=sync: what each action gave back, and what can be read from "
            + "the algorithm at the end",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = AlgorithmResultDTO.class),
                    examples = @ExampleObject(name = "kmeans", summary = "The groups and their centers",
                            value = MlExamples.RESULT_K_MEANS)))
    @APIResponse(responseCode = "202", description = "It runs in the background; Location is the address of the job",
            headers = @Header(name = "Location", description = "GET it to see the state of the job",
                    schema = @Schema(type = SchemaType.STRING)),
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "It starts now", value = MlExamples.ALGORITHM_JOB)))
    @APIResponse(responseCode = "400", description = "A name or a value does not fit; the detail says where and what is "
            + "expected",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "input", summary = "A value is missing",
                            value = MlExamples.ERROR_INPUT)))
    @APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "forbidden", summary = "A viewer runs an algorithm",
                            value = AuthExamples.ERROR_FORBIDDEN)))
    @APIResponse(responseCode = "404", description = "No such algorithm; demos are in POST /ml/examples/{key}/runs",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = MlExamples.ERROR_ALGORITHM)))
    @APIResponse(responseCode = "409", description = "It needs a formula, or it is a component",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "formula", summary = "It needs a formula",
                            value = MlExamples.ERROR_FORMULA)))
    @APIResponse(responseCode = "422", description = "mode=sync: MerLabCore cannot calculate with these values; the "
            + "message is its own",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "values", summary = "More groups than points",
                            value = MlExamples.ERROR_VALUES)))
    public Response runAlgorithm(
            @Parameter(description = "Id of the algorithm, from GET /ml/algorithms",
                    example = AlgorithmExamples.K_MEANS_ID) @PathParam(ApiPaths.Params.ID) String id,
            @Parameter(description = "Wins over the mode of the body; empty to use that one",
                    schema = @Schema(enumeration = {SYNC, ASYNC}))
            @QueryParam("mode") @Pattern(regexp = MODE) String mode,
            @Valid @NotNull AlgorithmRunDTO body,
            @Context SecurityContext security, @Context HttpHeaders headers, @Context UriInfo uri) {
        boolean wait = mode == null || mode.isEmpty() ? body.synchronous() : SYNC.equals(mode);
        return run(JobType.ML_ALGORITHM, AlgorithmMapper.toPayload(mlCore.algorithm(id).id(), body), wait, security,
                headers, uri);
    }

    /** Starts a job; with {@code wait} the answer is its result, if it comes in time. */
    private Response run(JobType type, Map<String, Object> payload, boolean wait, SecurityContext security,
            HttpHeaders headers, UriInfo uri) {
        String user = security.getUserPrincipal().getName();
        StartedJob started = orchestrator.startJob(type, payload, headers.getHeaderString(CorrelationIds.HEADER), user);
        Optional<JobResult> result = wait ? started.await(SYNC_WAIT) : Optional.empty();
        Job job = jobs.get(user, security.isUserInRole(Roles.ADMIN), started.id());
        if (result.isEmpty()) {
            return Response.accepted(JobMapper.toDTO(job))
                    .location(uri.getBaseUriBuilder().path(ApiPaths.Jobs.RESOURCE).path(job.id().toString()).build())
                    .build();
        }
        ErrorDTO error = JobMapper.toResultDTO(job, result.get()).error();
        return error != null ? Response.status(error.status()).entity(error).build()
                : Response.ok(AlgorithmMapper.toResultDTO(result.get().value())).build();
    }

    @GET
    @Path(ApiPaths.Ml.COMPONENTS)
    @Operation(summary = "Search the components",
            description = "The classes that help the algorithms: data, interfaces, "
            + "drawing, storing. They calculate nothing by themselves.")
    @APIResponse(responseCode = "200", description = "One page of what was found, possibly nothing",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = AlgorithmDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")})))
    public PageDTO<AlgorithmDTO> components(
            @Parameter(description = TEXT) @QueryParam("q") String q,
            @Parameter(description = "Only this category, such as data or rpn; empty for all")
            @QueryParam("category") String category,
            @Parameter(description = "Only this state; empty for all", schema = @Schema(enumeration = {
                    "IMPLEMENTED", "INFRASTRUCTURE_ONLY", "EXPERIMENTAL"}))
            @QueryParam("status") @Pattern(regexp = STATUS) String status,
            @Parameter(description = OFFSET) @QueryParam("offset")
            @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = LIMIT) @QueryParam("limit")
            @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT) @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit) {
        return AlgorithmMapper.toPage(mlCore.components(AlgorithmMapper.toQuery(q, category, status)),
                AlgorithmMapper::toDTO, offset, limit);
    }

    @GET
    @Path(ApiPaths.Ml.CATALOG)
    @Operation(summary = "Search the whole catalog",
            description = "Algorithms, components and demos in one list. Demos that open a "
            + "window are here, too, with executable=false: they only run in the IDE.")
    @APIResponse(responseCode = "200", description = "One page of what was found, possibly nothing",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = AlgorithmDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")})))
    public PageDTO<AlgorithmDTO> catalog(
            @Parameter(description = TEXT) @QueryParam("q") String q,
            @Parameter(description = "Only this category, such as ml or Clustering; empty for all")
            @QueryParam("category") String category,
            @Parameter(description = "Only this state; empty for all", schema = @Schema(enumeration = {
                    "IMPLEMENTED", "INFRASTRUCTURE_ONLY", "EXPERIMENTAL"}))
            @QueryParam("status") @Pattern(regexp = STATUS) String status,
            @Parameter(description = OFFSET) @QueryParam("offset")
            @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = LIMIT) @QueryParam("limit")
            @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT) @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit) {
        return AlgorithmMapper.toPage(mlCore.catalog(AlgorithmMapper.toQuery(q, category, status)),
                AlgorithmMapper::toDTO, offset, limit);
    }

    @GET
    @Path(ApiPaths.Ml.EXAMPLES)
    @Operation(summary = "Search the demos",
            description = "Programs that show how an algorithm works, always with their own data. "
            + "Run one with POST /ml/examples/{key}/runs.")
    @APIResponse(responseCode = "200", description = "One page of what was found, possibly nothing",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = ExampleDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "kmeans", summary = "q=kmeans, limit=1",
                            value = MlExamples.EXAMPLES)))
    public PageDTO<ExampleDTO> examples(
            @Parameter(description = TEXT) @QueryParam("q") String q,
            @Parameter(description = "Only this category, such as Clustering; empty for all")
            @QueryParam("category") String category,
            @Parameter(description = OFFSET) @QueryParam("offset")
            @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = LIMIT) @QueryParam("limit")
            @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT) @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit) {
        return AlgorithmMapper.toPage(mlCore.examples(AlgorithmMapper.toQuery(q, category, null)),
                AlgorithmMapper::toExampleDTO, offset, limit);
    }

    @POST
    @Path(ApiPaths.Ml.EXAMPLE_RUNS)
    @RolesAllowed(Roles.ANALYST)
    @Operation(summary = "Run a demo",
            description = "Needs the role ANALYST. Demos run one after the other. With mode=sync you "
            + "get what it shows; with async, or if it takes longer than 30 seconds, you get a job to follow under /jobs.")
    @APIResponse(responseCode = "200", description = "mode=sync: its text, and its chart as a web page if it has one",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = AlgorithmResultDTO.class),
                    examples = @ExampleObject(name = "kmeans", summary = "K-Means (shortened)", value = MlExamples.RUN)))
    @APIResponse(responseCode = "202", description = "It runs in the background; Location is the address of the job",
            headers = @Header(name = "Location", description = "GET it to see the state of the job",
                    schema = @Schema(type = SchemaType.STRING)),
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = JobDTO.class),
                    examples = @ExampleObject(name = "job", summary = "Waits for its turn", value = MlExamples.RUN_JOB)))
    @APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "forbidden", summary = "A viewer runs a demo",
                            value = AuthExamples.ERROR_FORBIDDEN)))
    @APIResponse(responseCode = "404", description = "No such demo",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown key",
                            value = MlExamples.ERROR_EXAMPLE)))
    @APIResponse(responseCode = "409", description = "It opens a window, so it only runs in the IDE",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "window", summary = "A demo with a window",
                            value = MlExamples.ERROR_WINDOW)))
    @APIResponse(responseCode = "422", description = "mode=sync: the demo failed; the message says why",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "failed", summary = "It needs another server",
                            value = MlExamples.ERROR_FAILED)))
    public Response runExample(
            @Parameter(description = "Key of the demo, from GET /ml/examples", example = "KMeans")
            @PathParam(ApiPaths.Params.KEY) String key,
            @Parameter(description = "sync waits for the result; async (the default) answers at once", example = SYNC,
                    schema = @Schema(enumeration = {SYNC, ASYNC}))
            @QueryParam("mode") @Pattern(regexp = MODE) String mode,
            @Context SecurityContext security, @Context HttpHeaders headers, @Context UriInfo uri) {
        return run(JobType.ML_EXAMPLE, Map.of(ExampleJobHandler.KEY, key), SYNC.equals(mode), security, headers, uri);
    }
}
