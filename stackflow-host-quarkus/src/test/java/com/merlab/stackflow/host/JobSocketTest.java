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

import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.job.JobEventDTO;
import com.merlab.stackflow.contract.job.JobEventsDTO;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocketHandshakeException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /ws/jobs/{jobId}} (D5.1) in the running application, with real connections and {@link JobCheckHandler}. */
@QuarkusTest
class JobSocketTest {

    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "Socket-Test-2026";

    @TestHTTPResource("/")
    URI server;

    @Inject
    OrchestratorService orchestrator;

    @Inject
    JobQueueDao jobs;

    @Inject
    EntityManager em;

    private final HttpClient http = HttpClient.newHttpClient();
    private final Map<String, Integer> users = new HashMap<>();
    private String owner;
    private String stranger;

    @BeforeEach
    void createUsers() throws InterruptedException {
        deleteEverything();
        owner = login("socket-owner", "ANALYST");
        stranger = login("socket-stranger", "ANALYST");
    }

    /** Also what a broken run has left behind, so one failure does not become seven. */
    @AfterEach
    void deleteEverything() throws InterruptedException {
        for (String user : List.of("socket-owner", "socket-stranger")) {
            for (Job job : jobs.list(new JobQuery(null, null, user, 0, 100))) {
                orchestrator.cancel(job.id());
                long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
                while (!jobs.find(job.id()).orElseThrow().status().isFinal() && System.nanoTime() < end) {
                    Thread.sleep(20);
                }
                QuarkusTransaction.requiringNew().run(() -> {
                    em.createQuery("DELETE FROM JobEvents e WHERE e.job.id = :id")
                            .setParameter("id", job.id().toString()).executeUpdate();
                    em.createQuery("DELETE FROM JobQueue j WHERE j.id = :id")
                            .setParameter("id", job.id().toString()).executeUpdate();
                });
            }
        }
        em.createQuery("SELECT u.id FROM Users u WHERE u.username LIKE 'socket-%'", Number.class).getResultList()
                .forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
        users.clear();
    }

    private String login(String name, String role) {
        users.computeIfAbsent(name, unknown -> TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"email\":\"" + name + "@merlab.local\",\"password\":\"" + PASSWORD
                        + "\",\"roles\":[\"" + role + "\"]}")
                .when().post(USERS).then().statusCode(201).extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post("/api/v1/auth/login").then().statusCode(200).extract().path("token");
    }

    private JobId job(String user, Map<String, Object> payload) {
        return orchestrator.scheduleJob(JobType.TEST_ECHO, payload, "c0ffee", user);
    }

    private String url(Object jobId) {
        return server.resolve("/stackflow/ws/jobs/" + jobId).toString();
    }

    private JobSocketClient follow(JobId id, String token) {
        return JobSocketClient.connect(http, url(id), "Authorization", "Bearer " + token);
    }

    private static JobEventsDTO until(JobSocketClient client, String status) throws InterruptedException {
        JobEventsDTO news;
        do {
            news = client.next();
        } while (!news.status().equals(status));
        return news;
    }

    @Test
    void aJobIsFollowedToItsEnd() throws Exception {
        JobId id = job("socket-owner", Map.of("endless", true));
        JobSocketClient client = follow(id, owner);
        List<JobEventDTO> events = new ArrayList<>();
        JobEventsDTO news;
        do {
            news = client.next();
            assertEquals(id.toString(), news.jobId());
            events.addAll(news.events());
        } while (events.isEmpty());
        assertEquals("STARTED", events.get(0).status());
        client.send("the server ignores this");

        orchestrator.cancel(id);
        news = until(client, "CANCELLED");
        assertEquals(1, news.nextSequence());
        assertEquals("1000 The job has ended", client.closed());
        assertFalse(client.hasMessages(), "nothing after the final state");
    }

    /** Whoever comes too late gets everything in one message; with {@code after}, only the rest. */
    @Test
    void aFinishedJobGivesOneMessage() throws Exception {
        JobId id = job("socket-owner", Map.of());
        until(follow(id, owner), "COMPLETED");

        JobSocketClient late = follow(id, owner);
        assertEquals(1, late.next().events().size());
        assertEquals("1000 The job has ended", late.closed());

        JobSocketClient informed = JobSocketClient.connect(http, url(id) + "?after=1", "Authorization", "Bearer " + owner);
        JobEventsDTO rest = informed.next();
        assertEquals("COMPLETED", rest.status());
        assertTrue(rest.events().isEmpty());
        assertEquals(1, rest.nextSequence());
        assertEquals("1008 after must be a whole number from 0 on", JobSocketClient.connect(http, url(id) + "?after=-1",
                "Authorization", "Bearer " + owner).closed());
    }

    @Test
    void onlyTheOwnerAndAnAdminFollowAJob() throws Exception {
        JobId id = job("socket-owner", Map.of("endless", true));
        assertEquals("1008 Job not found: " + id, follow(id, stranger).closed());
        assertEquals("1008 Job not found: 42",
                JobSocketClient.connect(http, url(42), "Authorization", "Bearer " + owner).closed());
        until(follow(id, login("socket-admin", "ADMIN")), "RUNNING");
    }

    /** Many clients at the same moment: everybody gets the own job and nobody the one of the other user. */
    @Test
    void clientsAreNeverMixedUp() throws Exception {
        JobId mine = job("socket-owner", Map.of("endless", true));
        JobId theirs = job("socket-stranger", Map.of("endless", true));
        List<CompletableFuture<JobSocketClient>> allowed = new ArrayList<>();
        List<CompletableFuture<JobSocketClient>> refused = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            allowed.add(CompletableFuture.supplyAsync(() -> follow(mine, owner)));
            refused.add(CompletableFuture.supplyAsync(() -> follow(mine, stranger)));
            allowed.add(CompletableFuture.supplyAsync(() -> follow(theirs, stranger)));
            refused.add(CompletableFuture.supplyAsync(() -> follow(theirs, owner)));
        }
        for (CompletableFuture<JobSocketClient> client : allowed) {
            until(client.join(), "RUNNING");
            client.join().close();
        }
        for (CompletableFuture<JobSocketClient> client : refused) {
            assertTrue(client.join().closed().startsWith("1008 Job not found"));
            assertFalse(client.join().hasMessages());
        }
    }

    @Test
    void aBrowserSendsTheTokenAsSubprotocol() throws Exception {
        JobSocketClient browser = JobSocketClient.connectAsBrowser(http, url(job("socket-owner", Map.of())), owner);
        assertEquals("bearer", browser.protocol());
        until(browser, "COMPLETED");
    }

    @Test
    void anApiKeyWorksToo() throws Exception {
        String key = RestAssured.given().header("Authorization", "Bearer " + owner).contentType(ContentType.JSON)
                .body("{\"name\":\"socket\"}").when().post("/api/v1/api-keys").then().statusCode(201).extract().path("secret");
        until(JobSocketClient.connect(http, url(job("socket-owner", Map.of())), "X-API-Key", key), "COMPLETED");
        assertEquals(401, refusal("X-API-Key", "sfk_unknown"));
    }

    @Test
    void withoutAValidLoginThereIsNoConnection() throws Exception {
        assertEquals(401, refusal());
        assertEquals(401, refusal("Authorization", "Bearer wrong"));
        RestAssured.given().when().get("/ws/jobs/42").then().statusCode(401).header("WWW-Authenticate", "Bearer")
                .body("code", equalTo("UNAUTHORIZED"));
        // a valid token of a user who does not exist (any more)
        assertEquals("1008 Missing, invalid or expired token", JobSocketClient.connect(http, url(42), "Authorization",
                "Bearer " + TestAuth.token()).closed());
    }

    private int refusal(String... headers) {
        CompletionException error = assertThrows(CompletionException.class,
                () -> JobSocketClient.connect(http, url(42), headers));
        return assertInstanceOf(WebSocketHandshakeException.class, error.getCause()).getResponse().statusCode();
    }
}
