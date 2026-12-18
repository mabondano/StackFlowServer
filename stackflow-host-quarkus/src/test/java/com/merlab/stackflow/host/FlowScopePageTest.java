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

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

import io.quarkus.test.junit.QuarkusTest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** {@link FlowScopePage}: the files of one folder, without a login, and nothing else of the disk. */
@QuarkusTest
class FlowScopePageTest {

    private static final Path PAGE = Path.of("target/flowscope/page");

    @BeforeAll
    static void build() throws IOException {
        Files.createDirectories(PAGE.resolve("assets"));
        Files.writeString(PAGE.resolve("index.html"), "<title>FlowScope</title>");
        Files.writeString(PAGE.resolve("assets/app-1a2b.js"), "let a;");
        Files.writeString(PAGE.resolveSibling("outside.txt"), "private");
        Files.createDirectories(PAGE.resolveSibling("page2"));
        Files.writeString(PAGE.resolveSibling("page2/outside.txt"), "private");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/flowscope/", "/flowscope/index.html", "/flowscope/runlogs", "/flowscope/projects/5?tab=run"})
    void pagesGiveTheIndex(String path) {
        given().get(path).then().statusCode(200).header("Content-Type", startsWith("text/html"))
                .header("Cache-Control", "no-cache").header("X-Frame-Options", "DENY").body(containsString("FlowScope"));
    }

    @Test
    void assetsStayInTheBrowser() {
        given().get("/flowscope/assets/app-1a2b.js").then().statusCode(200)
                .header("Content-Type", containsString("javascript"))
                .header("Cache-Control", containsString("immutable")).body(equalTo("let a;"));
        given().head("/flowscope/assets/app-1a2b.js").then().statusCode(200).header("Content-Length", "6");
        given().get("/flowscope/assets/old.js").then().statusCode(404);
    }

    @Test
    void theAddressWithoutSlashGoesToThePage() {
        given().redirects().follow(false).get("/flowscope").then().statusCode(302)
                .header("Location", endsWith("/stackflow/flowscope/"));
        given().get("/flowscopes").then().statusCode(404);
    }

    @ParameterizedTest
    @ValueSource(strings = {"../outside.txt", "%2e%2e/outside.txt", "..%2foutside.txt", "..%5coutside.txt",
        "assets/..%2f..%2foutside.txt", "assets/..%5c..%5coutside.txt", "..%2fpage2%2foutside.txt", "%252e%252e%252foutside.txt",
        "C:%5cWindows%5cwin.ini", "%2fetc%2fpasswd", "index.html%00", "index.html::$DATA"})
    void nothingOutsideTheFolder(String path) {
        given().urlEncodingEnabled(false).get("/flowscope/" + path).then().body(not(containsString("private")))
                .body(not(containsString("[fonts]"))).body(not(containsString("root:")));
    }

    @Test
    void theApiStillAsksForALogin() {
        given().header("Origin", "http://localhost:8090").get("/api/v1/projects").then().statusCode(401);
        given().post("/flowscope/").then().statusCode(not(200));
    }
}
