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
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** F1.3: POST, GET and DELETE of /files with a WAV and a PNG; a user sees only the own files. */
@QuarkusTest
class FileResourceTest {

    private static final String FILES = "/api/v1/files";
    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "File-Test-2026";

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String stranger;
    private String admin;

    @BeforeEach
    void createUsers() {
        owner = login("file-owner", "ANALYST");
        stranger = login("file-stranger", "ANALYST");
        admin = login("file-admin", "ADMIN");
    }

    @AfterEach
    void deleteUsers() {
        users.values().forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
    }

    private String login(String name, String role) {
        users.put(name, TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"email\":\"" + name + "@merlab.local\",\"password\":\"" + PASSWORD
                        + "\",\"roles\":[\"" + role + "\"]}")
                .when().post(USERS).then().statusCode(201).extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post("/api/v1/auth/login").then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token);
    }

    /** One second of a 440 Hz tone, 8 kHz, 16 bit, mono. */
    private static byte[] wav() throws IOException {
        int rate = 8000;
        byte[] samples = new byte[rate * 2];
        for (int i = 0; i < rate; i++) {
            short value = (short) (Math.sin(2 * Math.PI * 440 * i / rate) * 12000);
            samples[2 * i] = (byte) value;
            samples[2 * i + 1] = (byte) (value >> 8);
        }
        AudioFormat format = new AudioFormat(rate, 16, 1, true, false);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(samples), format, rate),
                AudioFileFormat.Type.WAVE, out);
        return out.toByteArray();
    }

    /** A small picture: a red diagonal on black. */
    private static byte[] png() throws IOException {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < 16; i++) {
            image.setRGB(i, i, 0xff0000);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static ValidatableResponse upload(String token, String name, byte[] bytes, String type) {
        return as(token).multiPart("file", name, bytes, type).when().post(FILES).then();
    }

    @Test
    void aWavAndAPngGoUpAndComeBackTheSame() throws Exception {
        byte[] wav = wav();
        byte[] png = png();
        String wavId = upload(owner, "voice.wav", wav, "audio/wav").statusCode(201)
                .body("fileName", equalTo("voice.wav")).body("mediaType", equalTo("audio/wav"))
                .body("sizeBytes", equalTo(wav.length)).body("sha256", equalTo(sha256(wav)))
                .body("origin", equalTo("UPLOAD")).extract().path("id");
        String pngId = upload(owner, "C:\\charts\\spectrum.png", png, "image/png").statusCode(201)
                .body("fileName", equalTo("spectrum.png")).extract().path("id");

        as(owner).when().get(FILES).then().statusCode(200).body("id", hasItem(wavId)).body("id", hasItem(pngId));
        as(owner).when().get(FILES + "/" + wavId).then().statusCode(200).body("sizeBytes", equalTo(wav.length));
        byte[] back = as(owner).when().get(FILES + "/" + wavId + "/content").then().statusCode(200)
                .contentType("audio/wav")
                .header("Content-Disposition", equalTo("attachment; filename*=UTF-8''voice.wav"))
                .extract().asByteArray();
        assertArrayEquals(wav, back);
        assertEquals(16, ImageIO.read(new ByteArrayInputStream(as(owner).when()
                .get(FILES + "/" + pngId + "/content").then().statusCode(200).extract().asByteArray())).getWidth());

        as(owner).when().delete(FILES + "/" + wavId).then().statusCode(204);
        as(owner).when().get(FILES + "/" + wavId).then().statusCode(404)
                .body("message", equalTo("File not found: " + wavId));
        as(owner).when().get(FILES).then().body("id", not(hasItem(wavId)));
        as(admin).when().delete(FILES + "/" + pngId).then().statusCode(204);
    }

    @Test
    void aStrangerDoesNotSeeTheFileAnAdminDoes() throws Exception {
        String id = upload(owner, "spectrum.png", png(), "image/png").statusCode(201).extract().path("id");
        as(stranger).when().get(FILES).then().statusCode(200).body("id", not(hasItem(id)));
        as(stranger).when().get(FILES + "/" + id).then().statusCode(404);
        as(stranger).when().get(FILES + "/" + id + "/content").then().statusCode(404);
        as(stranger).when().delete(FILES + "/" + id).then().statusCode(404);
        as(admin).when().get(FILES).then().statusCode(200).body("id", hasItem(id));
        as(admin).when().get(FILES + "/" + id).then().statusCode(200);
        as(owner).when().delete(FILES + "/" + id).then().statusCode(204);
    }

    @Test
    void aFormWithoutFileIs400AndAViewerGets403() {
        as(owner).multiPart("other", "x").when().post(FILES).then().statusCode(400)
                .body("message", equalTo("The form needs a part named file"));
        String viewer = login("file-viewer", "VIEWER");
        as(viewer).when().get(FILES).then().statusCode(403);
        RestAssured.given().when().get(FILES).then().statusCode(401);
    }
}
