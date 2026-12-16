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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.storage.dao.StreamDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.StreamResults;
import com.merlab.stackflow.storage.entity.Streams;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** {@link StreamService}, and the states for {@link StreamProcessorServiceBean}. */
@ApplicationScoped
@Transactional
public class StreamServiceBean implements StreamService {

    static final String CREATED = "CREATED";
    static final String RUNNING = "RUNNING";
    static final String STOPPED = "STOPPED";
    static final String FAILED = "FAILED";

    private final StreamDao streams;
    private final UserDao users;
    private final ProjectService projects;
    private final PipelineService pipelines;
    private final PipelineExecutor executor;
    private final StreamSources sources;

    @Inject
    public StreamServiceBean(StreamDao streams, UserDao users, ProjectService projects, PipelineService pipelines,
            PipelineExecutor executor, StreamSources sources) {
        this.streams = streams;
        this.users = users;
        this.projects = projects;
        this.pipelines = pipelines;
        this.executor = executor;
        this.sources = sources;
    }

    @Override
    public List<SavedStream> list(String username, boolean admin, int offset, int limit) {
        return streams.find(whose(username, admin), offset, limit).stream().map(StreamServiceBean::saved).toList();
    }

    @Override
    public long count(String username, boolean admin) {
        return streams.count(whose(username, admin));
    }

    private Long whose(String username, boolean admin) {
        return admin ? null : user(username).getId();
    }

    @Override
    public SavedStream get(String username, boolean admin, long id) {
        return saved(visible(username, admin, id));
    }

    @Override
    public SavedStream create(String username, boolean admin, StreamContent content) {
        Streams stream = new Streams(user(username).getId(), CREATED);
        fill(stream, username, admin, content);
        streams.save(stream);
        return saved(stream);
    }

    @Override
    public SavedStream update(String username, boolean admin, long id, StreamContent content) {
        streams.lock(id); // before anything is read
        Streams stream = changeable(username, admin, id);
        notRunning(stream);
        fill(stream, username, admin, content);
        streams.update(stream);
        return saved(stream);
    }

    private void fill(Streams stream, String username, boolean admin, StreamContent content) {
        if (stream.getProjectId() == null || stream.getProjectId() != content.projectId()) { // who left it keeps it
            projects.get(username, admin, content.projectId());
        }
        ProgramToRun toRun = pipelines.find(content.projectId(), content.pipelineVersion());
        if (toRun == null || toRun.pipeline().version() == 0) {
            throw new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("pipelineVersion",
                    content.pipelineVersion() == null ? "project " + content.projectId() + " has no pipeline yet"
                            : "the pipeline of project " + content.projectId() + " has no version "
                                    + content.pipelineVersion())));
        }
        sources.check(users.findById(stream.getCreatorId()).getUsername(), content);
        stream.setName(content.name());
        stream.setDescription(content.description());
        stream.setSourceType(content.sourceType());
        stream.setWindowType(content.windowType());
        stream.setWindowUnit(content.window().unit().name());
        stream.setWindowSize(content.window().size());
        stream.setWindowSlide(content.window().slide());
        stream.setProjectId(content.projectId());
        stream.setPipelineVersion(toRun.pipeline().version());
        stream.setConfigJson(content.config().isEmpty() ? null : DataManagerServiceBean.write(content.config()));
        stream.setRetentionDays(content.retentionDays());
        stream.setSourceJson(content.source().isEmpty() ? null : DataManagerServiceBean.write(content.source()));
        executor.validate(request(saved(stream, 0)));
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        streams.lock(id); // before anything is read
        Streams stream = visible(username, admin, id);
        Long user = user(username).getId();
        if (!admin && !user.equals(stream.getCreatorId())
                && !user.equals(projects.get(username, false, stream.getProjectId()).getOwner().getId())) {
            throw new ForbiddenException("Only its creator, the owner of the project or an ADMIN may delete stream " + id);
        }
        notRunning(stream);
        streams.delete(stream);
    }

    private static void notRunning(Streams stream) {
        if (RUNNING.equals(stream.getState())) {
            throw new ConflictException("Stream " + stream.getId() + " is running; stop it first");
        }
    }

    @Override
    public void checkMaySend(String username, boolean admin, long id) {
        changeable(username, admin, id);
    }

    @Override
    public List<StreamResult> results(String username, boolean admin, long id, int offset, int limit) {
        visible(username, admin, id);
        return streams.findResults(id, offset, limit).stream().map(StreamServiceBean::result).toList();
    }

    @Override
    public List<StreamResult> resultsAfter(String username, boolean admin, long id, long windowIndex, int limit) {
        visible(username, admin, id);
        return streams.findResultsAfter(id, windowIndex, limit).stream().map(StreamServiceBean::result).toList();
    }

    @Override
    public long countResults(String username, boolean admin, long id) {
        visible(username, admin, id);
        return streams.countResults(id);
    }

    /**
     * Writes down that it runs, if it can.
     *
     * @throws ConflictException (409) if it runs already, or something is missing; one detail for each
     */
    SavedStream markRunning(String username, boolean admin, long id) {
        streams.lock(id); // before anything is read
        Streams stream = changeable(username, admin, id);
        if (RUNNING.equals(stream.getState())) {
            throw new ConflictException("Stream " + id + " is already running");
        }
        Users creator = users.findById(stream.getCreatorId());
        boolean creatorIsAdmin = creator.getRolesList().stream().anyMatch(role -> "ADMIN".equals(role.getName()));
        ProgramToRun toRun = pipelines.find(stream.getProjectId(), stream.getPipelineVersion());
        // how many signals a point brings is only known with the first one
        List<ErrorDetail> missing = executor.missing(creator.getUsername(), creatorIsAdmin, toRun, request(saved(stream)))
                .stream().filter(one -> !ProgramCheck.DATA.equals(one.field())).toList();
        if (!missing.isEmpty()) {
            throw new ConflictException("Stream " + id + " cannot run; missing: "
                    + missing.stream().map(ErrorDetail::field).collect(Collectors.joining(", ")), missing);
        }
        sources.check(creator.getUsername(), saved(stream).content()); // a file may be gone
        streams.setState(id, RUNNING, null);
        return saved(streams.findById(id));
    }

    /** @throws ConflictException (409) if it does not run */
    SavedStream markStopped(String username, boolean admin, long id) {
        streams.lock(id); // before anything is read
        Streams stream = changeable(username, admin, id);
        if (!RUNNING.equals(stream.getState())) {
            throw new ConflictException("Stream " + id + " is not running");
        }
        streams.setState(id, STOPPED, null);
        return saved(streams.findById(id));
    }

    /** Those that were running when the server ended. */
    List<SavedStream> leftRunning() {
        return streams.findByState(RUNNING).stream().map(StreamServiceBean::saved).toList();
    }

    /** The name of the creator: with its rights every window is calculated. */
    String creator(SavedStream stream) {
        return users.findById(stream.createdBy()).getUsername();
    }

    static PipelineRunRequest request(SavedStream stream) {
        StreamContent content = stream.content();
        return new PipelineRunRequest(content.projectId(), content.pipelineVersion(), List.of(), content.config(),
                List.of());
    }

    private static SavedStream saved(Streams stream) {
        return saved(stream, stream.getId());
    }

    private static SavedStream saved(Streams stream, long id) {
        StreamContent content = new StreamContent(stream.getName(), stream.getDescription(), stream.getSourceType(),
                stream.getWindowType(), new WindowSpec(WindowSpec.Unit.valueOf(stream.getWindowUnit()),
                        stream.getWindowSize(), stream.getWindowSlide()),
                stream.getProjectId(), stream.getPipelineVersion(), DataManagerServiceBean.object(stream.getConfigJson()),
                stream.getRetentionDays(), DataManagerServiceBean.object(stream.getSourceJson()));
        return new SavedStream(id, content, stream.getState(), stream.getErrorMessage(), stream.getNextWindow(),
                stream.getNextPosition(), stream.getDroppedPoints(), stream.getCreatorId(), stream.getCreatedAt());
    }

    private static StreamResult result(StreamResults stored) {
        List<StackElement> outputs = null;
        Map<String, Double> metrics = null;
        if (stored.getErrorCode() == null) {
            Map<String, Object> stack = Map.of(PipelineRunRequest.PROJECT_ID, 1, PipelineRunRequest.STACK_SNAPSHOT,
                    DataManagerServiceBean.list(stored.getOutputsJson()));
            outputs = PipelineRunRequest.of(stack).stackSnapshot();
            metrics = new LinkedHashMap<>();
            for (Map.Entry<String, Object> one : DataManagerServiceBean.object(stored.getMetricsJson()).entrySet()) {
                metrics.put(one.getKey(), ((Number) one.getValue()).doubleValue());
            }
        }
        return new StreamResult(stored.getStreamId(), stored.getWindowIndex(), stored.getWindowStart(),
                stored.getWindowEnd(), stored.getPointCount(), outputs, metrics, stored.getErrorCode(),
                stored.getErrorMessage(), stored.getProducedAt());
    }

    private Streams visible(String username, boolean admin, long id) {
        Streams stream = streams.findById(id);
        if (stream == null || !admin && !user(username).getId().equals(stream.getCreatorId())
                && !projects.isVisible(username, false, stream.getProjectId())) {
            throw new NotFoundException("Stream not found: " + id);
        }
        return stream;
    }

    private Streams changeable(String username, boolean admin, long id) {
        Streams stream = visible(username, admin, id);
        if (!admin && !user(username).getId().equals(stream.getCreatorId())) {
            throw new ForbiddenException("Only its creator or an ADMIN may change, start, stop or feed stream " + id);
        }
        return stream;
    }

    private Users user(String username) {
        Users user = username == null ? null : users.findByUsername(username);
        if (user == null) {
            throw new UnauthorizedException("Missing, invalid or expired token"); // deleted after the login
        }
        return user;
    }
}
