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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.pipeline.SavedStream;
import com.merlab.stackflow.pipeline.StreamContent;
import com.merlab.stackflow.pipeline.StreamPoint;
import com.merlab.stackflow.pipeline.StreamProcessorService;
import com.merlab.stackflow.pipeline.StreamResult;
import com.merlab.stackflow.pipeline.StreamService;
import com.merlab.stackflow.pipeline.WindowSpec;
import com.merlab.stackflow.pipeline.WindowSpec.Unit;
import com.merlab.stackflow.scenario.AlertService;
import com.merlab.stackflow.storage.entity.AlertEvents;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link StreamProcessorService} and {@link StreamService} (I1.3) with the real database and MerLabCore. */
@QuarkusTest
class StreamProcessorTest {

    private static final String USERS = "/api/v1/users";
    private static final String OWNER = "stream-owner";
    private static final String MEMBER = "stream-member";

    @Inject
    StreamProcessorService processor;

    @Inject
    StreamService streams;

    @Inject
    PipelineService pipelines;

    @Inject
    ProjectService projects;

    @Inject
    AlertService alerts;

    private final List<Integer> users = new ArrayList<>();
    private long project;

    @BeforeEach
    void createAProject() {
        for (String name : List.of(OWNER, MEMBER)) {
            String user = "{\"username\":\"" + name + "\",\"email\":\"" + name
                    + "@merlab.local\",\"password\":\"Stream-Test-2026\",\"roles\":[\"ANALYST\"]}";
            users.add(TestAuth.given().contentType(ContentType.JSON).body(user).when().post(USERS).then().statusCode(201)
                    .extract().path("id"));
        }
        project = projects.create(OWNER, "stream-test", null).getId();
        projects.addMember(OWNER, false, project, users.get(1));
        program("mean");
    }

    @AfterEach
    void deleteThem() {
        for (SavedStream stream : streams.list(OWNER, false, 0, 100)) {
            if ("RUNNING".equals(stream.state())) {
                processor.stop(OWNER, false, stream.id());
            }
        }
        if (projects.isVisible(OWNER, false, project)) {
            projects.delete(OWNER, false, project);
        }
        users.forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
    }

    private void program(String operation) {
        pipelines.save(OWNER, false, project, new PipelineDefinition(List.of(PipelineStep.of(StepKind.RPN, operation))));
    }

    private StreamContent content(WindowSpec window, Map<String, Object> config) {
        return new StreamContent("prices", null, "REST", window.slide() == window.size() ? "TUMBLING" : "SLIDING", window,
                project, null, config, 7, null);
    }

    private long started(WindowSpec window) {
        long id = streams.create(OWNER, false, content(window, Map.of())).id();
        assertEquals("RUNNING", processor.start(OWNER, false, id).state());
        return id;
    }

    private static List<StreamPoint> points(double... values) {
        List<StreamPoint> points = new ArrayList<>();
        for (double value : values) {
            points.add(new StreamPoint(null, List.of(value)));
        }
        return points;
    }

    private static void waitFor(BooleanSupplier end) throws InterruptedException {
        for (int i = 0; i < 200 && !end.getAsBoolean(); i++) {
            Thread.sleep(50);
        }
        assertTrue(end.getAsBoolean(), "it takes too long");
    }

    /** The oldest first, when there are so many. */
    private List<StreamResult> results(long id, int count) throws InterruptedException {
        waitFor(() -> streams.countResults(OWNER, false, id) >= count);
        List<StreamResult> results = new ArrayList<>(streams.results(OWNER, false, id, 0, 100));
        assertEquals(count, results.size());
        Collections.reverse(results);
        return results;
    }

    @Test
    void everyWindowRunsThePipeline() throws Exception {
        long id = started(new WindowSpec(Unit.COUNT, 3, 1));
        processor.accept(id, "REST", points(1, 2));
        processor.accept(id, "REST", points(3, 4, 11));
        List<StreamResult> results = results(id, 3);
        assertEquals(List.of(2.0, 3.0, 6.0), results.stream().map(one -> one.outputs().get(0).value()).toList());
        assertEquals(List.of(0L, 1L, 2L), results.stream().map(StreamResult::windowIndex).toList());
        assertEquals(List.of(2L, 5L, 3L), List.of(results.get(2).windowStart(), results.get(2).windowEnd(),
                (long) results.get(2).pointCount()));

        assertEquals("STOPPED", processor.stop(OWNER, false, id).state());
        assertThrows(ConflictException.class, () -> processor.accept(id, "REST", points(5)));
        assertThrows(ConflictException.class, () -> processor.stop(OWNER, false, id));
        SavedStream again = processor.start(OWNER, false, id);
        assertEquals(List.of(3L, 5L), List.of(again.nextWindow(), again.nextPosition()));
        processor.accept(id, "REST", points(7, 7, 7)); // the window was empty
        assertEquals(List.of(3L, 5L), List.of(results(id, 4).get(3).windowIndex(), results(id, 4).get(3).windowStart()));
    }

    @Test
    void aWindowThatFailsDoesNotStopTheStream() throws Exception {
        long id = started(new WindowSpec(Unit.MILLISECONDS, 10, 10));
        assertEquals("points[0].timestamp", assertThrows(ValidationFailedException.class,
                () -> processor.accept(id, "REST", points(1))).details().get(0).field());
        processor.accept(id, "REST", List.of(new StreamPoint(1L, List.of(1.0)), new StreamPoint(2L, List.of(1.0, 2.0)),
                new StreamPoint(12L, List.of(5.0)), new StreamPoint(3L, List.of(9.0)), new StreamPoint(25L, List.of(6.0))));
        List<StreamResult> results = results(id, 2);
        assertEquals("VALIDATION_FAILED", results.get(0).errorCode());
        assertNull(results.get(0).outputs());
        assertEquals(5.0, results.get(1).outputs().get(0).value());
        assertEquals("RUNNING", streams.get(OWNER, false, id).state());
        assertEquals(1, streams.get(OWNER, false, id).droppedPoints());
    }

    @Test
    void theChannelsAreSignalsInTheirOrder() throws Exception {
        program("-");
        long id = started(new WindowSpec(Unit.COUNT, 2, 2));
        processor.accept(id, "REST", List.of(new StreamPoint(null, List.of(10.0, 1.0)),
                new StreamPoint(null, List.of(20.0, 2.0))));
        assertEquals(List.of(9.0, 18.0), results(id, 1).get(0).outputs().get(0).value());
    }

    @Test
    void aWindowThatIsTooLargeFails() throws Exception {
        long id = started(new WindowSpec(Unit.COUNT, 1_000_000, 1));
        List<StreamPoint> many = Collections.nCopies(10_000, new StreamPoint(null,
                Collections.nCopies(64, 1.0)));
        processor.accept(id, "REST", many);
        processor.accept(id, "REST", many);
        waitFor(() -> "FAILED".equals(streams.get(OWNER, false, id).state()));
        assertTrue(streams.get(OWNER, false, id).errorMessage().contains("make it smaller"));
        assertNull(processor.start(OWNER, false, id).errorMessage());
    }

    @Test
    void onlyTheCreatorChangesItAndNotWhileItRuns() {
        long id = started(new WindowSpec(Unit.COUNT, 3, 3));
        StreamContent other = content(new WindowSpec(Unit.COUNT, 5, 5), Map.of());
        assertEquals(id, streams.get(MEMBER, false, id).id());
        assertThrows(ForbiddenException.class, () -> streams.update(MEMBER, false, id, other));
        assertThrows(ForbiddenException.class, () -> processor.stop(MEMBER, false, id));
        assertThrows(ForbiddenException.class, () -> streams.delete(MEMBER, false, id));
        assertThrows(ConflictException.class, () -> streams.update(OWNER, false, id, other));
        assertThrows(ConflictException.class, () -> streams.delete(OWNER, false, id));
        assertThrows(ConflictException.class, () -> processor.start(OWNER, false, id));
        processor.stop(OWNER, false, id);
        assertEquals(5, streams.update(OWNER, false, id, other).content().window().size());
        streams.delete(OWNER, false, id);
        assertThrows(NotFoundException.class, () -> streams.get(OWNER, false, id));
    }

    @Test
    void whatIsMissingIsToldBeforeItStarts() {
        program("window movavg");
        WindowSpec window = new WindowSpec(Unit.COUNT, 3, 3);
        long id = streams.create(OWNER, false, content(window, Map.of())).id();
        assertEquals("config.window", assertThrows(ConflictException.class, () -> processor.start(OWNER, false, id))
                .details().get(0).field());
        streams.update(OWNER, false, id, content(window, Map.of("window", 2)));
        assertEquals("RUNNING", processor.start(OWNER, false, id).state());
        StreamContent wrong = new StreamContent("x", null, "REST", "TUMBLING", window, project, 99, Map.of(), 7, null);
        assertThrows(ValidationFailedException.class, () -> streams.create(OWNER, false, wrong));
    }

    @Test
    void aDeletedProjectEndsItsStreams() throws Exception {
        long id = started(new WindowSpec(Unit.COUNT, 2, 2));
        projects.delete(OWNER, false, project);
        processor.accept(id, "REST", points(1, 2));
        waitFor(() -> {
            try {
                processor.accept(id, "REST", points());
                return false;
            } catch (ConflictException e) {
                return true;
            }
        });
        assertThrows(NotFoundException.class, () -> streams.get(OWNER, false, id));
    }

    /** N2.2: the line alert of a program arrives as an alert, with the real MerLabCore. */
    @Test
    void aMerlynixProgramRaisesAlerts() throws InterruptedException {
        pipelines.save(OWNER, false, project, new PipelineDefinition(List.of(new PipelineStep(StepKind.MERLYNIX, "means",
                Map.of("code", """
                        pipeline means
                            input: price
                            param fast = 2
                            diff = movavg(price, fast) - movavg(price, 4)
                            output: last(diff)
                            alert REVIEW "The fast mean goes above" when crosses_up(diff, 0)
                            alert REVIEW "The fast mean goes below" when crosses_down(diff, 0)
                        end
                        """)))));
        long id = started(new WindowSpec(Unit.COUNT, 6, 1));
        processor.accept(id, "REST", points(5, 5, 4, 3, 2, 1, 4, 7, 9, 5, 1, 1));

        List<StreamResult> results = results(id, 7);
        List<AlertEvents> events = new ArrayList<>(alerts.alerts(OWNER, false, null, null, 0, 100));
        Collections.reverse(events);

        double before = 0;
        int crossings = 0;
        for (int i = 0; i < results.size(); i++) {
            double now = (Double) results.get(i).outputs().get(0).value();
            if (i > 0 && (before <= 0 && now > 0 || before >= 0 && now < 0)) {
                AlertEvents alert = events.get(crossings);
                assertEquals(i, alert.getWindowIndex());
                assertEquals(now > 0 ? "The fast mean goes above" : "The fast mean goes below", alert.getMessage());
                assertEquals("means", alert.getRuleName());
                assertEquals("REVIEW", alert.getSignal());
                assertNull(alert.getRuleId());
                crossings++;
            }
            before = now;
        }
        assertEquals(2, crossings);
        assertEquals(crossings, events.size());
        TestAuth.given().when().get("/api/v1/alerts").then().statusCode(200);
    }
}
