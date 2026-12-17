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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagTool;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pegasus.devapp.minitool.DevAppMiniToolRegistryFactory;
import pegasus.devapp.config.DevAppConfigurationLoader;

/** Files that PegasusRAG makes or reads, and its tools (J11). */
class PegasusFilesTest {

    @TempDir
    Path folder;

    @Test
    void onlyItsOwnFilesAreTaken() throws IOException {
        Path root = Files.createDirectories(folder.resolve("target"));
        Path song = Files.writeString(Files.createDirectories(root.resolve("a b")).resolve("song.mid"), "MThd");
        Path secret = Files.writeString(folder.resolve("secret.txt"), "secret");
        PegasusFiles files = new PegasusFiles(root);
        String answer = "- MIDI playback file: " + song + "\n" + song + "\nArtifact: " + secret + "\n"
                + root + File.separator + ".." + File.separator + "secret.txt\n" + root.resolve("gone.mid");
        List<RagDocument> found = files.named(answer);
        assertEquals(List.of("song.mid"), found.stream().map(RagDocument::name).toList());
        Files.delete(song);
        assertEquals("MThd", new String(found.get(0).content().get().readAllBytes()));
        assertEquals("- MIDI playback file: song.mid", files.hide("- MIDI playback file: " + song, null));
    }

    @Test
    void aFileIsLentToTheLibrary() {
        Path input = folder.resolve("input");
        Path file = PegasusFiles.write(input, new RagDocument("..\\A 4.wav", 1,
                () -> new ByteArrayInputStream(new byte[1])));
        assertEquals(input, file.getParent());
        assertTrue(Files.exists(file));
        PegasusFiles.delete(input, file);
        assertFalse(Files.exists(input));
    }

    @Test
    void theToolsOfTheLibraryWork() {
        PegasusTools tools = new PegasusTools(
                DevAppMiniToolRegistryFactory.create(new DevAppConfigurationLoader().loadMiniToolConfig("local-ollama")));
        assertTrue(tools.list().contains(new RagTool("generate-midi-file", List.of("fileName", "content"))));
        RagTool.Result song = tools.run("generate-midi-file", Map.of("fileName", "unit-test.mid", "content", "C | Am"),
                null);
        assertEquals("unit-test.mid", song.file().name());
        assertTrue(song.file().sizeBytes() > 20);
        assertThrows(NotFoundException.class, () -> tools.run("coffee", Map.of(), null));
        assertThrows(UnprocessableResultException.class,
                () -> tools.run("read-output-file", Map.of("fileName", "gone.txt"), null));
        tools.run("delete-output-file", Map.of("fileName", "unit-test.mid"), null);
    }
}
