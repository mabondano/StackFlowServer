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

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.monitor.MetricSource;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.jobs.WorkerServiceBean;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.StreamSourcePort;
import com.merlab.stackflow.storage.dao.StreamDao;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.StreamResults;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

/** {@link StreamProcessorService}: the points wait in the memory, the results go to the database. */
@ApplicationScoped
public class StreamProcessorServiceBean implements StreamProcessorService, MetricSource {

    private static final Logger LOG = Logger.getLogger(StreamProcessorServiceBean.class.getName());

    /** Size of the column {@code error_message}. */
    private static final int MAX_MESSAGE = 1024;

    /** Old results are looked for at most so often. */
    private static final Duration CLEANING = Duration.ofHours(1);

    private final StreamServiceBean streams;
    private final StreamDao dao;
    private final PipelineExecutor pipeline;
    private final StreamLimitsBean limits;
    private final StreamSources sources;
    private final StreamResultBus bus;
    private final Event<StreamResult> results;
    private final Executor threads;
    private final Map<Long, Running> running = new ConcurrentHashMap<>();
    private Instant cleaned = Instant.EPOCH;

    @Inject
    public StreamProcessorServiceBean(StreamServiceBean streams, StreamDao dao, PipelineExecutor pipeline,
            StreamLimitsBean limits, StreamSources sources, StreamResultBus bus, Event<StreamResult> results) {
        this(streams, dao, pipeline, limits, sources, bus, results,
                WorkerServiceBean.ownThreads(limits.parallelism()));
    }

    StreamProcessorServiceBean(StreamServiceBean streams, StreamDao dao, PipelineExecutor pipeline,
            StreamLimitsBean limits, StreamSources sources, StreamResultBus bus, Event<StreamResult> results,
            Executor threads) {
        this.streams = streams;
        this.dao = dao;
        this.pipeline = pipeline;
        this.limits = limits;
        this.sources = sources;
        this.bus = bus;
        this.results = results;
        this.threads = threads;
    }

    @Override
    public synchronized SavedStream start(String username, boolean admin, long id) {
        SavedStream stream = streams.markRunning(username, admin, id);
        open(stream);
        return stream;
    }

    private void open(SavedStream stream) {
        Running one = new Running(stream, streams.creator(stream), limits.bufferPoints());
        running.put(stream.id(), one);
        StreamSourcePort source = sources.find(one.source);
        if (source != null) {
            try {
                one.follow(source.open(one.username, stream.content().source(), new SourceReceiver(one)));
            } catch (RuntimeException e) {
                fail(one, e);
            }
        }
    }

    @Override
    public synchronized SavedStream stop(String username, boolean admin, long id) {
        SavedStream stream = streams.markStopped(username, admin, id);
        Running one = running.remove(id);
        if (one != null) {
            long lost = one.end();
            if (lost > 0) {
                dao.addDropped(id, lost);
            }
        }
        return stream;
    }

    @Override
    public synchronized void resume() {
        for (SavedStream stream : streams.leftRunning()) {
            if (!running.containsKey(stream.id())) {
                if (stream.errorMessage() != null) { // a problem of its source before
                    dao.setState(stream.id(), StreamServiceBean.RUNNING, null);
                }
                open(stream);
                LOG.info("Stream " + stream.id() + " goes on with window " + stream.nextWindow());
            }
        }
        clean();
    }

    @Override
    public Map<String, Double> metrics() {
        return Map.of("streams.running", (double) running.size());
    }

    @Override
    public void close() {
        running.values().forEach(Running::end);
    }

    @Override
    public void accept(long id, String source, List<StreamPoint> points) {
        Running one = running.get(id);
        if (one == null) {
            throw new ConflictException("Stream " + id + " is not running; start it first");
        }
        if (!one.source.equals(source)) {
            throw new ConflictException("Stream " + id + " takes its points from " + one.source + ", not from " + source);
        }
        if (one.window.unit() == WindowSpec.Unit.MILLISECONDS) {
            for (int i = 0; i < points.size(); i++) {
                if (points.get(i).timestamp() == null) {
                    throw new ValidationFailedException("Request is invalid", List.of(
                            new ErrorDetail("points[" + i + "].timestamp", "a window in milliseconds needs it")));
                }
            }
        }
        one.lost.addAndGet(one.buffer.add(points));
        schedule(one);
    }

    private void schedule(Running one) {
        if (one.scheduled.compareAndSet(false, true)) {
            threads.execute(() -> work(one));
        }
    }

    /** One window; then the other streams have their turn. */
    private void work(Running one) {
        boolean more = false;
        try {
            boolean last = one.sourceEnded;
            StreamWindow window = one.ended ? null : one.nextWindow();
            if (window != null) {
                calculate(one, window);
                more = true;
            } else if (last) {
                finish(one);
            }
        } catch (RuntimeException | Error e) {
            fail(one, e);
        } finally {
            one.scheduled.set(false);
        }
        if (!one.ended && (more || one.sourceEnded || one.buffer.size() > 0)) {
            schedule(one);
        }
    }

    private void calculate(Running one, StreamWindow window) {
        PipelineOutcome outcome = null;
        StackflowException error = null;
        try {
            PipelineRunRequest request = one.request;
            outcome = pipeline.run(one.username, new PipelineRunRequest(request.projectId(), request.version(), List.of(),
                    request.config(), window.toStack()), one).outcome();
        } catch (StackflowException e) {
            error = e;
        } catch (IllegalArgumentException e) { // points of different sizes
            error = new ValidationFailedException(e.getMessage(), List.of());
        }
        StreamResults result = new StreamResults(one.id, one.windowIndex, window.start(), window.end(),
                window.points().size(), Instant.now().truncatedTo(ChronoUnit.MILLIS));
        if (error == null) {
            result.setOutputsJson(DataManagerServiceBean.write(
                    outcome.stack().stream().map(PipelineRunRequest::toMap).toList()));
            result.setMetricsJson(DataManagerServiceBean.write(outcome.metrics()));
        } else {
            result.setErrorCode(error.code().name());
            result.setErrorMessage(cut(StepFailedException.reason(error)));
        }
        synchronized (one) {
            if (one.ended) {
                return; // half a result is none
            }
            if (!dao.saveResult(result, one.position, one.takeLost())) {
                one.end(); // deleted with its project
                running.remove(one.id, one);
            }
            one.windowIndex++;
        }
        // first the alerts (I3.2), so who sees the result finds them
        results.fire(new StreamResult(one.id, result.getWindowIndex(), window.start(), window.end(), result.getPointCount(),
                outcome == null ? null : outcome.stack(), outcome == null ? null : outcome.metrics(),
                result.getErrorCode(), result.getErrorMessage(), result.getProducedAt(),
                outcome == null ? List.of() : outcome.alerts()));
        bus.publish(one.id);
        clean();
    }

    /** The stream cannot go on: a window is too large, or the database is gone. */
    private void fail(Running one, Throwable error) {
        synchronized (one) {
            if (one.ended) {
                return;
            }
            one.end();
            running.remove(one.id, one);
            boolean known = error instanceof IllegalStateException;
            if (error instanceof SourceException) { // nothing wrong with the server
                LOG.warning("Stream " + one.id + " has failed: " + error.getMessage());
            } else {
                LOG.log(Level.SEVERE, "Stream " + one.id + " has failed", error);
            }
            try {
                dao.setState(one.id, StreamServiceBean.FAILED, known ? cut(error.getMessage())
                        : "Unexpected error in window " + one.windowIndex + "; the server log has the cause.");
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "The end of stream " + one.id + " could not be stored", e);
            }
        }
    }

    /** The source has nothing more, and everything is calculated. */
    private synchronized void finish(Running one) {
        if (one.ended) {
            return;
        }
        running.remove(one.id, one);
        long lost = one.end();
        if (lost > 0) {
            dao.addDropped(one.id, lost);
        }
        dao.setState(one.id, StreamServiceBean.STOPPED, null);
        LOG.info("Stream " + one.id + " has stopped: its source has come to its end");
    }

    /** The source has a problem, or none any more ({@code null}); the stream runs on. */
    private synchronized void problem(Running one, String message) {
        if (one.ended) {
            return;
        }
        if (message == null) {
            LOG.info("The source of stream " + one.id + " sends again");
        } else {
            LOG.warning("The source of stream " + one.id + " sends nothing: " + message);
        }
        try {
            dao.setState(one.id, StreamServiceBean.RUNNING, cut(message));
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "The problem of stream " + one.id + " could not be stored", e);
        }
    }

    /** Why a source gives up. */
    private static final class SourceException extends IllegalStateException {

        private static final long serialVersionUID = 1L;

        private SourceException(String message) {
            super(message);
        }
    }

    /** From a source to its stream (I4.1). */
    private final class SourceReceiver implements StreamSourcePort.Receiver {

        private final Running one;

        private SourceReceiver(Running one) {
            this.one = one;
        }

        @Override
        public void point(Long timestamp, List<Double> values) {
            if (!one.ended) {
                one.lost.addAndGet(one.buffer.add(List.of(new StreamPoint(timestamp, values))));
                schedule(one);
            }
        }

        @Override
        public int room() {
            return one.buffer.room();
        }

        @Override
        public void problem(String message) {
            StreamProcessorServiceBean.this.problem(one, message);
        }

        @Override
        public void ended(String error) {
            if (error == null) {
                one.sourceEnded = true;
                schedule(one);
            } else {
                fail(one, new SourceException(error));
            }
        }
    }

    /** Deletes what is older than the days its stream keeps it. */
    private void clean() {
        synchronized (limits) {
            Instant now = Instant.now();
            if (cleaned.plus(CLEANING).isAfter(now)) {
                return;
            }
            cleaned = now;
        }
        int deleted = dao.deleteOldResults(Instant.now());
        if (deleted > 0) {
            LOG.info(deleted + " old results of streams deleted");
        }
    }

    private static String cut(String text) {
        return text == null || text.length() <= MAX_MESSAGE ? text : text.substring(0, MAX_MESSAGE);
    }

    /** A stream in the memory. Only {@link #work} uses the assembler, one thread at a time. */
    private static final class Running implements StepListener {

        private final long id;
        private final String username;
        private final String source;
        private final PipelineRunRequest request;
        private final WindowSpec window;
        private final Buffer buffer;
        private final WindowAssembler assembler;
        private final AtomicLong lost = new AtomicLong();
        private final AtomicBoolean scheduled = new AtomicBoolean();
        private long windowIndex;
        private long position;
        private volatile boolean ended;
        private volatile boolean sourceEnded;
        private StreamSourcePort.Connection connection;

        private Running(SavedStream stream, String username, int bufferPoints) {
            this.id = stream.id();
            this.username = username;
            this.source = stream.content().sourceType();
            this.request = StreamServiceBean.request(stream);
            this.window = stream.content().window();
            this.buffer = new Buffer(bufferPoints);
            this.assembler = new WindowAssembler(window, stream.nextPosition(), MerLabCorePort.MAX_VALUES);
            this.windowIndex = stream.nextWindow();
            this.position = stream.nextPosition();
        }

        /** The source may have ended before it is here. */
        private synchronized void follow(StreamSourcePort.Connection source) {
            connection = source;
            if (ended) {
                source.close();
            }
        }

        /** Takes points until a window is complete; {@code null} if there are not enough. */
        private StreamWindow nextWindow() {
            StreamWindow next = assembler.next();
            for (StreamPoint point = next == null ? buffer.poll() : null; point != null;
                    point = next == null ? buffer.poll() : null) {
                assembler.add(point);
                position++;
                next = assembler.next();
            }
            return next;
        }

        private long takeLost() {
            return lost.getAndSet(0) + assembler.takeLate();
        }

        /** Points that were lost and not stored yet; the late ones of the last window are not worth a lock. */
        private synchronized long end() {
            ended = true;
            if (connection != null) {
                connection.close();
            }
            return lost.getAndSet(0);
        }

        @Override
        public boolean isStopped() {
            return ended;
        }

        @Override
        public void started(int index, PipelineStep step) {
            // the result says enough
        }

        @Override
        public void completed(int index, PipelineStep step, List<StackElement> stack, List<String> saved) {
            // the result says enough
        }

        @Override
        public void failed(int index, PipelineStep step, String message) {
            // the result has the error
        }
    }
}
