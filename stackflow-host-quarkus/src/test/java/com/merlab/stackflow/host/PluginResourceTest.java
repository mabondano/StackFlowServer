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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code /admin/plugins} (L1.5) with the jar of stackflow-plugin-example, which Maven builds before. */
@QuarkusTest
class PluginResourceTest {

    private static final String API = "/api/v1";
    private static final String PLUGINS = API + "/admin/plugins";
    private static final String SIGNAL = "{\"type\":\"SIGNAL\",\"value\":[1,3,5]}";

    /** The jar of this build. */
    static Path example() throws IOException {
        try (DirectoryStream<Path> jars = Files.newDirectoryStream(Path.of("../stackflow-plugin-example/target"),
                "stackflow-plugin-example-*SNAPSHOT.jar")) {
            return jars.iterator().next();
        }
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private static ValidatableResponse upload(String token, byte[] bytes, String name) {
        return RestAssured.given().header("Authorization", "Bearer " + token)
                .multiPart("file", name, bytes,
                        "application/octet-stream").when().post(API + "/files").then().statusCode(201);
    }

    private static ValidatableResponse register(String token, Object file, String sha256, boolean enable) {
        return as(token).body("{\"fileId\":\"" + file + "\",\"sha256\":\"" + sha256 + "\",\"enable\":" + enable + "}")
                .when().post(PLUGINS).then();
    }

    private static ValidatableResponse evaluate(String token, String expression) {
        return as(token).body("{\"expression\":\"" + expression + "\",\"variables\":{\"a\":" + SIGNAL + "}}")
                .when().post(API + "/stack/evaluate").then();
    }

    @Test
    void theExampleAddsOperationsAndAFormat() {
        TestUser.with("plugin-admin", List.of("ADMIN"), token -> {
            ValidatableResponse jar;
            try {
                jar = upload(token, Files.readAllBytes(example()), "example.jar");
            } catch (IOException e) {
                throw new AssertionError(e);
            }
            Object file = jar.extract().path("id");
            String sha256 = jar.extract().path("sha256");
            register(token, file, "0".repeat(64), true).statusCode(409);
            int id = register(token, file, sha256, false).statusCode(201).body("state", equalTo("REGISTERED"))
                    .body("name", equalTo("example")).body("provides", empty()).extract().path("id");
            try {
                as(token).when().get(API + "/operations/ex.above").then().statusCode(404);
                as(token).when().post(PLUGINS + "/" + id + "/enable").then().statusCode(200)
                        .body("state", equalTo("ENABLED")).body("provides", contains("ex.above", "ex.peak", "LINES"));
                register(token, file, sha256, true).statusCode(409);
                works(token);
                as(token).when().post(PLUGINS + "/" + id + "/disable").then().statusCode(200)
                        .body("state", equalTo("DISABLED"));
                as(token).when().get(API + "/operations/ex.above").then().statusCode(404);
                evaluate(token, "a 2 ex.above").statusCode(400);
            } finally {
                as(token).when().delete(PLUGINS + "/" + id).then().statusCode(204);
            }
            as(token).when().delete(PLUGINS + "/" + id).then().statusCode(404);
            as(token).queryParam("entity", "PLUGIN").when().get(API + "/history").then().statusCode(200)
                    .body("items.description", hasItem("Plugin example enabled"));
        });
    }

    private static void works(String token) {
        as(token).queryParam("source", "PLUGIN").when().get(API + "/operations").then().body("total", equalTo(2))
                .body("items.token", contains("ex.above", "ex.peak"));
        evaluate(token, "a 2 ex.above").statusCode(200).body("stack[0].value", equalTo(2.0f));
        evaluate(token, "a a + ex.peak").statusCode(200).body("stack[0].value", equalTo(10.0f));
        as(token).body("{\"inputs\":[" + SIGNAL + ",{\"type\":\"SCALAR\",\"value\":4}]}").when()
                .post(API + "/operations/ex.above/execute").then().statusCode(200).body("outputs[0].value", equalTo(1.0f));

        // a program that was never possible before: the pipeline asks for the list each time
        int project = as(token).body("{\"name\":\"plugin-project\"}").when().post(API + "/projects").then().statusCode(201)
                .extract().path("id");
        as(token).body("{\"steps\":[{\"kind\":\"RPN\",\"operation\":\"2 ex.above\"}]}").when()
                .put(API + "/projects/" + project + "/pipeline").then().statusCode(200);
        as(token).when().delete(API + "/projects/" + project).then().statusCode(204);

        Object lines = upload(token, "volts\n1\n2.5\n".getBytes(StandardCharsets.UTF_8), "volts.txt").extract().path("id");
        String body = "{\"fileId\":\"" + lines + "\",\"format\":\"%s\",\"options\":{\"skip\":%d}}";
        int signal = as(token).body(body.formatted("LINES", 1)).when().post(API + "/signals/import").then().statusCode(201)
                .body("length", equalTo(2)).body("meta.format", equalTo("LINES")).extract().path("id");
        as(token).when().delete(API + "/signals/" + signal).then().statusCode(204);
        as(token).body(body.formatted("LINES", 0)).when().post(API + "/signals/import").then().statusCode(400)
                .body("message", equalTo("The file is no LINES: Line 1 is no number"));
        as(token).body(body.formatted("XLSX", 0)).when().post(API + "/signals/import").then().statusCode(400)
                .body("details[0].message", containsString("IMAGE, LINES]"));
        as(token).body(body.formatted("LINES", 0)).when().post(API + "/datasets/import").then().statusCode(400)
                .body("details[0].message", containsString("LINES does not make a dataset"));
        as(token).when().get(API + "/admin/components").then().body("find { it.name == 'plugins' }.properties.enabled",
                equalTo("1"));
    }

    @Test
    void onlyForAnAdminAndOnlyPlugins() {
        TestAuth.givenAs("ANALYST").when().get(PLUGINS).then().statusCode(403);
        TestAuth.givenAs("ANALYST").when().post(PLUGINS + "/1/enable").then().statusCode(403);
        RestAssured.given().when().get(PLUGINS).then().statusCode(401);
        TestAuth.given().when().get(PLUGINS).then().statusCode(200).body("", empty());
        TestUser.with("plugin-admin", List.of("ADMIN"), token -> {
            ValidatableResponse text = upload(token, new byte[] {1}, "x.jar");
            register(token, text.extract().path("id"), text.extract().path("sha256"), true).statusCode(400)
                    .body("details[0].message", equalTo("the file is no jar with a manifest"));
            register(token, "x", "0".repeat(64), true).statusCode(400);
        });
    }
}
