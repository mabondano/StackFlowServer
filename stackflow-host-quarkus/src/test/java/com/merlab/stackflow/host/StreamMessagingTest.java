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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.adapter.jakarta.stream.StreamPointPublisher;
import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.pipeline.StreamContent;
import com.merlab.stackflow.pipeline.StreamPoint;
import com.merlab.stackflow.pipeline.StreamProcessorService;
import com.merlab.stackflow.pipeline.StreamResult;
import com.merlab.stackflow.pipeline.StreamService;
import com.merlab.stackflow.pipeline.WindowSpec;
import com.merlab.stackflow.pipeline.WindowSpec.Unit;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link StreamPointPublisher} and {@code SignalProcessorConsumer} (I2.3) with the real channel. */
@QuarkusTest
class StreamMessagingTest {

    private static final String USERS = "/api/v1/users";
    private static final String OWNER = "streammsg-owner";

    @Inject
    StreamPointPublisher publisher;

    @Inject
    StreamProcessorService processor;

    @Inject
    StreamService streams;

    @Inject
    PipelineService pipelines;

    @Inject
    ProjectService projects;

    private int user;
    private long project;

    @BeforeEach
    void createAProject() {
        user = TestAuth.given().contentType(ContentType.JSON).body("{\"username\":\"" + OWNER + "\",\"email\":\"" + OWNER
                + "@merlab.local\",\"password\":\"Stream-Test-2026\",\"roles\":[\"ANALYST\"]}").when().post(USERS).then()
                .statusCode(201).extract().path("id");
        project = projects.create(OWNER, "streammsg", null).getId();
        pipelines.save(OWNER, false, project,
                new PipelineDefinition(List.of(PipelineStep.of(StepKind.RPN, "mean"))));
    }

    @AfterEach
    void deleteThem() {
        projects.delete(OWNER, false, project);
        TestAuth.given().when().delete(USERS + "/" + user).then().statusCode(204);
    }

    private long started(String source) {
        long id = streams.create(OWNER, false, new StreamContent("live", null, source, "TUMBLING",
                new WindowSpec(Unit.COUNT, 2, 2), project, null, Map.of(), 7, null)).id();
        processor.start(OWNER, false, id);
        return id;
    }

    private void send(long id, double value) throws Exception {
        publisher.send(id, List.of(new StreamPoint(null, List.of(value)))).toCompletableFuture().get(20, TimeUnit.SECONDS);
    }

    @Test
    void messagesFeedAStreamAndAWrongOneDisturbsNobody() throws Exception {
        long id = started("MESSAGING");
        long other = started("REST");
        send(id, 1);
        assertInstanceOf(ConflictException.class, assertThrows(ExecutionException.class, () -> send(other, 1)).getCause());
        assertThrows(ExecutionException.class, () -> send(-1, 1));
        for (int i = 2; i <= 400; i++) {
            send(id, i);
        }
        for (int i = 0; i < 400 && streams.countResults(OWNER, false, id) < 200; i++) {
            Thread.sleep(50);
        }
        List<StreamResult> results = streams.results(OWNER, false, id, 0, 1000);
        assertEquals(200, results.size());
        assertEquals(399.5, results.get(0).outputs().get(0).value(), "in order, none lost");
    }
}
