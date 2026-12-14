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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.signals.miniserver.AlgorithmCatalog;
import com.merlab.signals.miniserver.AlgorithmDescriptor;
import com.merlab.signals.miniserver.ExampleRegistry;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.InfoDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.ml.AlgorithmDTO;
import com.merlab.stackflow.contract.ml.AlgorithmResultDTO;
import com.merlab.stackflow.contract.ml.ExampleDTO;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Everything the miniserver of MerLabCore can do, the REST can do (E4.4, DISENO_REST_UNIFICADO §5.6). There is one test
 * for each of its commands. What it would answer comes from the same library classes it uses; it is never started.
 */
class MerLabCoreParityIT extends AbstractStackflowIT {

    private static final String ML = ApiPaths.API_BASE + ApiPaths.Ml.RESOURCE;
    private static final AlgorithmCatalog CATALOG = AlgorithmCatalog.defaultCatalog();

    /** Demos with a main() that the catalog of MerLabCore does not list; the server offers them (E32.1). */
    private static final Set<String> EXTRA_DEMOS = Set.of("LLMExampleDemo", "LLMExampleDemo2", "LLMExampleDemo3",
            "LogRegSimpleAlternative", "DataSetPersistence", "DataSetPersistence2");

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private static String ok(HttpResponse<String> answer) {
        assertEquals(200, answer.statusCode(), answer.body());
        return answer.body();
    }

    private <T> Set<String> all(String path, TypeReference<PageDTO<T>> type, Function<T, String> name) throws Exception {
        Set<String> names = new TreeSet<>();
        PageDTO<T> page;
        do {
            page = JSON.readValue(ok(get(ML + path + (path.contains("?") ? "&" : "?") + "limit=500&offset=" + names.size())),
                    type);
            page.items().stream().map(name).forEach(names::add);
        } while (!page.items().isEmpty() && names.size() < page.total());
        return names;
    }

    private Set<String> ids(String path) throws Exception {
        return all(path, new TypeReference<PageDTO<AlgorithmDTO>>() {
        }, AlgorithmDTO::id);
    }

    private static Set<String> ids(List<AlgorithmDescriptor> entries) {
        return entries.stream().map(AlgorithmDescriptor::id).collect(Collectors.toCollection(TreeSet::new));
    }

    /** {@code list}, {@code list algorithms} and {@code /examples}: without the demos that open a window (DA-010). */
    @Test
    void list() throws Exception {
        Set<String> demos = all("/examples", new TypeReference<PageDTO<ExampleDTO>>() {
        }, ExampleDTO::key);
        Set<String> inTheIde = new TreeSet<>(ExampleRegistry.all().keySet());
        demos.removeAll(EXTRA_DEMOS);
        assertTrue(inTheIde.containsAll(demos));
        inTheIde.removeAll(demos);
        assertEquals(27, inTheIde.size(), inTheIde.toString());
        assertTrue(ids("/catalog").containsAll(inTheIde), "they are in the catalog, too");
    }

    @Test
    void listComponents() throws Exception {
        Set<String> classes = ids("/algorithms");
        classes.addAll(ids("/components"));
        assertEquals(ids(CATALOG.list().stream().filter(entry -> !entry.executable()).toList()), classes);
    }

    @Test
    void listAll() throws Exception {
        Set<String> server = ids("/catalog");
        assertTrue(server.containsAll(EXTRA_DEMOS), "the demos that MerLabCore does not list (E32.1)");
        server.removeAll(EXTRA_DEMOS);
        assertEquals(ids(CATALOG.list()), server);
    }

    @Test
    void searchAlgorithms() throws Exception {
        for (String query : List.of("kmeans", "transformer", "Clustering")) {
            assertEquals(ids(CATALOG.search(query)), ids("/catalog?q=" + query), query);
        }
    }

    @Test
    void describeAlgorithm() throws Exception {
        AlgorithmDescriptor expected = CATALOG.find("com.merlab.signals.ml.KMeansProcessor2");
        AlgorithmDTO actual = JSON.readValue(ok(get(ML + "/algorithms/" + expected.id())), AlgorithmDTO.class);
        assertEquals(new AlgorithmDTO(expected.id(), expected.aliases(), expected.displayName(), expected.category(),
                expected.description(), expected.status().name(), expected.configurableParameters(),
                true, actual.create(), actual.actions()), actual); // MerLabCore lists it, the REST also runs it
        assertTrue(actual.actions().stream().anyMatch(action -> action.name().equals("fit")));
    }

    /** {@code run KMeans}: the text and the chart of the demo. */
    @Test
    void run() throws Exception {
        AlgorithmResultDTO result = JSON.readValue(ok(sendJson("POST", ML + "/examples/KMeans/runs?mode=sync", "")),
                AlgorithmResultDTO.class);
        assertTrue(result.success());
        assertTrue(result.consoleOutput().length() > 20, result.consoleOutput());
        assertNotNull(result.chartHtml());
    }

    /** {@code version} and {@code /health}. */
    @Test
    void versionAndHealth() throws Exception {
        assertNotNull(JSON.readValue(ok(get(ApiPaths.API_BASE + ApiPaths.Info.RESOURCE)), InfoDTO.class).version());
        ok(get(ApiPaths.API_BASE + ApiPaths.Health.RESOURCE + ApiPaths.Health.LIVE));
    }
}
