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
package com.merlab.stackflow.adapter.pegasus;

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagTool;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import pegasus.devapp.DevAppRuntimeFactory;
import pegasus.devapp.config.DevAppConfigurationLoader;
import pegasus.devapp.minitool.DevAppMiniToolRegistryFactory;
import pegasus.runtime.minitool.DeleteOutputFileMiniTool;
import pegasus.runtime.minitool.ExportRunLogSummaryMiniTool;
import pegasus.runtime.minitool.ListOutputFilesMiniTool;
import pegasus.runtime.minitool.MiniToolRegistry;
import pegasus.runtime.minitool.MiniToolRequest;
import pegasus.runtime.minitool.MiniToolResult;
import pegasus.runtime.minitool.ReadOutputFileMiniTool;
import pegasus.runtime.minitool.SaveMidiFileMiniTool;

/** The MiniTools of PegasusRAG (J11.1), with the same folders the engine uses. */
final class PegasusTools {

    private static final String FILE_NAME = "fileName";
    /** The library does not tell what its tools take; all others take a name and a text. */
    private static final Map<String, List<String>> PARAMETERS = Map.of(
            ListOutputFilesMiniTool.ID, List.of("extension", "limit"),
            ReadOutputFileMiniTool.ID, List.of(FILE_NAME),
            DeleteOutputFileMiniTool.ID, List.of(FILE_NAME),
            ExportRunLogSummaryMiniTool.ID, List.of(FILE_NAME),
            SaveMidiFileMiniTool.ID, List.of(FILE_NAME, "contentBase64"));

    private final MiniToolRegistry registry;

    PegasusTools(MiniToolRegistry registry) {
        this.registry = registry;
    }

    /** The tools in the folders of the profile the engine runs with. */
    static PegasusTools start() {
        return new PegasusTools(DevAppMiniToolRegistryFactory.create(
                new DevAppConfigurationLoader().loadMiniToolConfig(DevAppRuntimeFactory.LOCAL_OLLAMA_RUNTIME)));
    }

    List<RagTool> list() {
        return registry.toolIds().stream().sorted()
                .map(id -> new RagTool(id, PARAMETERS.getOrDefault(id, List.of(FILE_NAME, "content")))).toList();
    }

    RagTool.Result run(String id, Map<String, String> parameters, byte[] content) {
        if (registry.find(id).isEmpty()) {
            throw new NotFoundException("Tool of PegasusRAG not found: " + id);
        }
        MiniToolResult result = registry.execute(new MiniToolRequest(id, parameters, content));
        if (!result.success()) {
            throw new UnprocessableResultException("The tool " + id + " failed: " + result.message(), null);
        }
        Path made = ReadOutputFileMiniTool.ID.equals(id) ? null : result.outputPath();
        try {
            RagDocument file = made != null && Files.isRegularFile(made) ? PegasusFiles.read(made) : null;
            return new RagTool.Result(result.message(), result.metadata(), file);
        } catch (IOException e) {
            throw new UncheckedIOException("The file of the tool cannot be read", e);
        }
    }
}
