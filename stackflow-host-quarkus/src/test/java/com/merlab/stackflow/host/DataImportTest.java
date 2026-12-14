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
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** F3.6: POST /signals/import, POST /datasets/import (at once, and by a DATA_IMPORT job) and the export. */
@QuarkusTest
class DataImportTest {

    private static final String API = "/api/v1";
    private static final String PASSWORD = "Import-Test-2026";
    private static final String HOUSES = "sqft,bedrooms,age,price\n750,2,10,150000\n800,3,5,165000\n";

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String stranger;

    @BeforeEach
    void createUsers() {
        owner = login("import-owner");
        stranger = login("import-stranger");
    }

    @AfterEach
    void deleteUsers() {
        users.values().forEach(id -> TestAuth.given().when().delete(API + "/users/" + id).then().statusCode(204));
    }

    private String login(String name) {
        users.put(name, TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"email\":\"" + name + "@merlab.local\",\"password\":\""
                        + PASSWORD + "\",\"roles\":[\"ANALYST\"]}")
                .when().post(API + "/users").then().statusCode(201).extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post(API + "/auth/login").then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token);
    }

    private static String upload(String token, String name, byte[] bytes, String type) {
        return as(token).multiPart("file", name, bytes, type).when().post(API + "/files").then().statusCode(201)
                .extract().path("id").toString();
    }

    private static String body(String fileId, String format, String options) {
        return "{\"fileId\":\"" + fileId + "\",\"format\":\"" + format + "\",\"options\":" + options + "}";
    }

    private static byte[] wav() throws IOException {
        byte[] data = {0, 0, 0, 64, 0, -128}; // 0, 0.5, -1 as 16 bit little endian
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(data), new AudioFormat(8000, 16, 1, true,
                false), 3), AudioFileFormat.Type.WAVE, out);
        return out.toByteArray();
    }

    @Test
    void aWavFileBecomesASignal() throws IOException {
        String file = upload(owner, "voice.wav", wav(), "audio/wav");
        int id = as(owner).contentType(ContentType.JSON).body(body(file, "WAV", "{\"channel\":0}"))
                .when().post(API + "/signals/import").then().statusCode(201)
                .header("Location", startsWith("http")).body("name", equalTo("voice"))
                .body("sampleRate", equalTo(8000.0f)).body("length", equalTo(3))
                .body("meta.format", equalTo("WAV")).body("meta.origin", equalTo("IMPORT")).extract().path("id");
        as(owner).when().get(API + "/signals/" + id + "/data").then().statusCode(200)
                .body("values", contains(0.0f, 0.5f, -1.0f));
        as(stranger).contentType(ContentType.JSON).body(body(file, "WAV", "{}")).when().post(API + "/signals/import")
                .then().statusCode(404).body("message", equalTo("File not found: " + file));
        as(owner).contentType(ContentType.JSON).body(body(file, "OHLCV_CSV", "{}")).when().post(API + "/signals/import")
                .then().statusCode(400).body("details[0].field", equalTo("format"));
        as(owner).contentType(ContentType.JSON).body(body(file, "WAV", "{\"delimiter\":\";\"}"))
                .when().post(API + "/signals/import").then().statusCode(400)
                .body("details[0].field", equalTo("options.delimiter"));
        as(owner).contentType(ContentType.JSON).body(body(file, "CSV", "{}")).when().post(API + "/datasets/import")
                .then().statusCode(400);
        as(owner).when().delete(API + "/signals/" + id).then().statusCode(204);
    }

    @Test
    void aCsvFileBecomesADatasetAndComesBack() {
        String file = upload(owner, "houses.csv", HOUSES.getBytes(StandardCharsets.UTF_8), "text/csv");
        int id = as(owner).contentType(ContentType.JSON).body(body(file, "CSV", "{\"name\":\"houses\"}"))
                .when().post(API + "/datasets/import").then().statusCode(201)
                .body("columns", contains("sqft", "bedrooms", "age", "price")).body("rows", equalTo(2))
                .body("origin", equalTo("IMPORT")).body("format", equalTo("CSV")).extract().path("id");
        String csv = as(owner).when().get(API + "/datasets/" + id + "/export").then().statusCode(200)
                .header("Content-Disposition", equalTo("attachment; filename*=UTF-8''houses.csv"))
                .extract().asString();
        assertEquals("sqft,bedrooms,age,price\n750.0,2.0,10.0,150000.0\n800.0,3.0,5.0,165000.0\n", csv);
        String json = as(owner).queryParam("format", "JSON").when().get(API + "/datasets/" + id + "/export").then()
                .statusCode(200).extract().asString();
        assertEquals("{\"columns\":[\"sqft\",\"bedrooms\",\"age\",\"price\"],\"rows\":[[750.0,2.0,10.0,150000.0],"
                + "[800.0,3.0,5.0,165000.0]]}", json);
        String again = upload(owner, "houses.json", json.getBytes(StandardCharsets.UTF_8), "application/json");
        as(owner).contentType(ContentType.JSON).body(body(again, "JSON", "{\"columns\":[\"price\"]}"))
                .when().post(API + "/signals/import").then().statusCode(201).body("length", equalTo(2));
        as(owner).queryParam("format", "XML").when().get(API + "/datasets/" + id + "/export").then().statusCode(400);
        as(stranger).when().get(API + "/datasets/" + id + "/export").then().statusCode(404);
        as(owner).contentType(ContentType.JSON).body(body(file, "CSV", "{\"projectId\":1}"))
                .when().post(API + "/datasets/import").then().statusCode(400)
                .body("details[0].field", equalTo("options.projectId"));
    }

    @Test
    void aLargeFileIsImportedByAJob() throws InterruptedException {
        StringBuilder candles = new StringBuilder("time,open,high,low,close,volume\n");
        for (int hour = 0; hour < 100; hour++) {
            candles.append(1_797_242_400L + 3600L * hour).append(",1.0841,1.0850,1.0838,1.0846,1500\n");
        }
        assertTrue(candles.length() >= 2048, "larger than %test.stackflow.data.importJobBytes");
        String file = upload(owner, "eurusd.csv", candles.toString().getBytes(StandardCharsets.UTF_8), "text/csv");
        String job = as(owner).contentType(ContentType.JSON).body(body(file, "OHLCV_CSV", "{\"name\":\"EURUSD H1\"}"))
                .when().post(API + "/datasets/import").then().statusCode(202).body("type", equalTo("DATA_IMPORT"))
                .extract().path("jobId");
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        String status;
        while (!List.of("COMPLETED", "FAILED").contains(status = as(owner).when().get(API + "/jobs/" + job)
                .path("status"))) {
            assertTrue(System.nanoTime() < end, "still " + status);
            Thread.sleep(20);
        }
        int id = as(owner).when().get(API + "/jobs/" + job + "/result").then().statusCode(200)
                .body("status", equalTo("COMPLETED")).extract().path("result.id");
        as(owner).when().get(API + "/datasets/" + id).then().statusCode(200).body("name", equalTo("EURUSD H1"))
                .body("rows", equalTo(100)).body("columns", contains("time", "open", "high", "low", "close", "volume"));
        as(owner).queryParam("offset", 1).queryParam("limit", 1).when().get(API + "/datasets/" + id + "/data")
                .then().body("rows[0][0]", equalTo(1.7972460E12f));
    }
}
