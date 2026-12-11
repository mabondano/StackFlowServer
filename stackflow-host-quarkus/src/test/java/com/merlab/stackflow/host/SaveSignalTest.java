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

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.contract.ml.AlgorithmExamples;
import com.merlab.stackflow.contract.operation.OperationRequests;
import com.merlab.stackflow.contract.stack.StackExamples;
import com.merlab.stackflow.storage.dao.SignalBytes;
import com.merlab.stackflow.storage.entity.SignalData;
import com.merlab.stackflow.storage.entity.Signals;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ExtractableResponse;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The operation {@code save} by REST (E5.15): the signal is in the database and stays on the stack. */
@QuarkusTest
class SaveSignalTest {

    private static final String API = "/api/v1";

    @Inject
    EntityManager em;

    private int user;
    private String token;

    @BeforeEach
    void logIn() {
        user = TestAuth.given().contentType(ContentType.JSON).body("{\"username\":\"save-analyst\",\"email\":"
                + "\"save-analyst@merlab.local\",\"password\":\"Save-Test-2026\",\"roles\":[\"ANALYST\"]}")
                .when().post(API + "/users").then().statusCode(201).extract().path("id");
        token = RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"save-analyst\",\"password\":\"Save-Test-2026\"}")
                .when().post(API + "/auth/login").then().statusCode(200).extract().path("token");
    }

    @AfterEach
    void cleanUp() {
        TestAuth.given().when().delete(API + "/users/" + user);
        QuarkusTransaction.requiringNew().run(() -> {
            em.createQuery("DELETE FROM SignalData").executeUpdate();
            em.createQuery("DELETE FROM Signals").executeUpdate();
        });
    }

    private ValidatableResponse post(String path, String body) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON).body(body)
                .when().post(API + path).then();
    }

    private Signals stored(String reference) {
        return QuarkusTransaction.requiringNew().call(() -> em.find(Signals.class,
                Long.valueOf(reference.substring("signal:".length()))));
    }

    private List<Double> values(Signals signal) {
        return QuarkusTransaction.requiringNew().call(() -> {
            List<Double> values = new ArrayList<>();
            em.createQuery("SELECT d FROM SignalData d WHERE d.signal.id = :id ORDER BY d.id", SignalData.class)
                    .setParameter("id", signal.getId()).getResultList()
                    .forEach(part -> values.addAll(SignalBytes.read(part.getData())));
            return values;
        });
    }

    private long count() {
        return QuarkusTransaction.requiringNew().call(
                () -> em.createQuery("SELECT COUNT(s) FROM Signals s", Long.class).getSingleResult());
    }

    @Test
    void oneOperation() {
        OperationRequests.Request example = OperationRequests.ALL.stream().filter(one -> one.name().equals("save"))
                .findFirst().orElseThrow();
        String reference = post("/operations/save/execute", example.body()).statusCode(200)
                .body("outputs[0].value", equalTo(List.of(21.4f, 21.9f, 22.3f, 22.1f)))
                .body("outputs[0].meta.ref", startsWith("signal:")).extract().path("outputs[0].meta.ref");
        Signals signal = stored(reference);
        assertEquals("Room temperature", signal.getName());
        assertEquals("SIGNAL", signal.getType());
        assertEquals(4, signal.getLength());
        assertEquals("{\"name\":\"Room temperature\",\"unit\":\"C\"}", signal.getMetaJson());
        assertEquals(List.of(21.4, 21.9, 22.3, 22.1), values(signal));
    }

    @Test
    void inAnExpression() {
        String reference = post("/stack/evaluate", StackExamples.EVALUATE_SAVE).statusCode(200)
                .body("stack[0].type", equalTo("SCALAR")).extract().path("saved[0]");
        assertEquals("Smoothed prices", stored(reference).getName());
        assertEquals(8, values(stored(reference)).size());
    }

    /** A {@code SignalManager} saves through StackFlow (E6.7). */
    @Test
    void withAnAlgorithm() {
        AlgorithmExamples.Example example = AlgorithmExamples.ALL.stream()
                .filter(one -> one.name().endsWith("SignalManager")).findFirst().orElseThrow();
        ExtractableResponse<Response> answer = post("/ml/algorithms/" + example.id() + "/runs", example.body())
                .statusCode(200).extract();
        Signals signal = stored(answer.path("saved[0]"));
        assertEquals(1, count());
        assertEquals(answer.jsonPath().getList("state.lastSignal").size(), signal.getLength());
        assertEquals("signal", signal.getName());
    }

    /** More than one row of {@code signal_data}. */
    @Test
    void aLongSignal() {
        String reference = post("/stack/evaluate", "{\"expression\":\"200000 1 3 0 0 gsinall save mean\"}").statusCode(200)
                .extract().path("saved[0]");
        List<Double> values = values(stored(reference));
        assertEquals(200_000, values.size());
        assertEquals(Math.sin(2 * Math.PI * 3 * 150_000 / 200_000), values.get(150_000), 1e-9);
    }

    @Test
    void onASession() {
        String session = post("/stack/sessions", "").statusCode(201).extract().path("id");
        String path = "/stack/sessions/" + session;
        post(path + "/push", "{\"elements\":[{\"type\":\"SIGNAL\",\"value\":[1,2]}]}").statusCode(200);
        String reference = post(path + "/apply", "{\"token\":\"save\"}").statusCode(200)
                .body("top.value", contains(1f, 2f)).extract().path("top.meta.ref");
        assertEquals("signal", stored(reference).getName());
    }

    @Test
    void ifTheExpressionFailsNothingIsStored() {
        post("/stack/evaluate", "{\"expression\":\"gsin save gsin save +  +\"}").statusCode(400)
                .body("details[0].message", equalTo("Token 6, +: needs 2 elements, the stack has 1"));
        assertEquals(0, count());
    }

    @Test
    void theSignalOutlivesItsUser() {
        String reference = post("/stack/evaluate", "{\"expression\":\"gsin save\"}").statusCode(200)
                .body("stack[0].meta.ref", startsWith("signal:")).extract().path("saved[0]");
        TestAuth.given().when().delete(API + "/users/" + user).then().statusCode(204);
        assertNull(QuarkusTransaction.requiringNew().call(() -> em.createQuery(
                "SELECT s.user FROM Signals s WHERE s.id = :id").setParameter("id", stored(reference).getId())
                .getResultStream().findFirst().orElse(null)));
        assertEquals(1, count());
    }
}
