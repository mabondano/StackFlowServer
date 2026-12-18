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

import com.merlab.stackflow.contract.common.ApiPaths;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.core.http.impl.MimeMapping;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * The web page FlowScope at {@code /stackflow/flowscope/}, from a folder outside this project: {@value #DIR}. A new build
 * of the page works at once, and without the folder the server works as before. The page opens without a login; its data
 * come from the REST API, which asks for one.
 *
 * <p>{@value #DIR} is only read from the configuration files and the environment, never from the database: everybody can
 * read what is in that folder, so nobody may change it over REST.</p>
 */
@ApplicationScoped
public class FlowScopePage {

    static final String DIR = "stackflow.flowscope.dir";

    private static final Logger LOG = Logger.getLogger(FlowScopePage.class.getName());
    private static final String PATH = "/flowscope";
    private static final String INDEX = "index.html";

    /** Their names change with their content. */
    private static final String ASSETS = "assets";

    /** Before the routes of Quarkus, which would answer 404. */
    private static final int ORDER = -10;

    private final Optional<String> dir;

    @Inject
    public FlowScopePage(@ConfigProperty(name = DIR) Optional<String> dir) {
        this.dir = dir;
    }

    /** @param router its paths are below {@code /stackflow} */
    void register(@Observes Router router) {
        if (dir.isEmpty()) {
            return;
        }
        Path folder = Path.of(dir.get()).toAbsolutePath().normalize();
        LOG.info(() -> Files.isRegularFile(folder.resolve(INDEX))
                ? "FlowScope is at " + ApiPaths.CONTEXT_ROOT + PATH + "/, from " + folder
                : "FlowScope is not there yet: no " + INDEX + " in " + folder);
        router.route(PATH + "*").method(HttpMethod.GET).method(HttpMethod.HEAD).order(ORDER)
                .blockingHandler(request -> answer(request, folder), false);
    }

    private static void answer(RoutingContext request, Path folder) {
        String path = request.normalizedPath().substring((ApiPaths.CONTEXT_ROOT + PATH).length());
        if (path.isEmpty()) {
            request.redirect(ApiPaths.CONTEXT_ROOT + PATH + "/");
            return;
        }
        if (!path.startsWith("/")) { // such as /flowscopes
            request.next();
            return;
        }
        try {
            Path root = folder.toRealPath();
            Path file = find(root, path.substring(1));
            boolean asset = path.startsWith("/" + ASSETS + "/");
            if (file == null && !asset) { // a page of FlowScope, which the browser itself knows
                file = find(root, INDEX);
            }
            if (file != null) {
                send(request, file, root.relativize(file).startsWith(ASSETS));
                return;
            }
        } catch (IOException e) {
            LOG.log(Level.FINE, "No file of FlowScope", e);
        }
        request.response().setStatusCode(404).putHeader(HttpHeaders.CONTENT_TYPE, "text/plain")
                .end("FlowScope has no such file");
    }

    /** @return {@code null} if it is no file of this folder; a link to the outside is none either */
    private static Path find(Path root, String path) {
        try {
            Path file = root.resolve(URLDecoder.decode(path.replace("+", "%2B"), StandardCharsets.UTF_8)).normalize();
            if (!file.startsWith(root) || !Files.isRegularFile(file)) {
                return null;
            }
            Path real = file.toRealPath();
            return real.startsWith(root) ? real : null;
        } catch (IllegalArgumentException | IOException e) {
            return null; // a wrong %, a name no file can have, or the file has just been deleted
        }
    }

    private static void send(RoutingContext request, Path file, boolean forever) throws IOException {
        HttpServerResponse response = request.response();
        response.putHeader(HttpHeaders.CACHE_CONTROL, forever ? "public, max-age=31536000, immutable" : "no-cache");
        if (request.request().method() == HttpMethod.HEAD) {
            response.putHeader(HttpHeaders.CONTENT_LENGTH, Long.toString(Files.size(file)));
            String type = MimeMapping.getMimeTypeForFilename(file.getFileName().toString());
            if (type != null) {
                response.putHeader(HttpHeaders.CONTENT_TYPE, type);
            }
            response.end();
            return;
        }
        response.sendFile(file.toString());
    }
}
