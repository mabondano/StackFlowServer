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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.entity.Users;
import com.merlab.stackflow.storage.file.FileStorageService;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** F2.3: signal:, dataset: and file: go to the stack and back, only for their owner. */
@QuarkusTest
class DataManagerTest {

    @Inject
    DataManagerService data;

    @Inject
    FileStorageService files;

    @Inject
    UserDao users;

    private void user(String name) {
        users.save(new Users(null, name, name + "@merlab.local", "x".repeat(60)));
    }

    @Test
    @TestTransaction
    void aSignalAndADatasetGoAndComeBack() {
        user("data-owner");
        user("data-stranger");
        String signal = data.save("data-owner", new StackElement(ElementType.VECTOR, null, List.of(1.0, 2.0, 3.0),
                Map.of("unit", "V")), "signal:ramp");
        StackElement loaded = data.load("data-owner", false, signal);
        assertEquals(ElementType.SIGNAL, loaded.type());
        assertEquals(List.of(1.0, 2.0, 3.0), loaded.value());
        assertEquals("ramp", loaded.meta().get("name"));
        assertEquals("V", loaded.meta().get("unit"));

        Map<String, Object> table = Map.of("inputs", List.of(List.of(1.0, 2.0), List.of(3.0, 4.0)),
                "targets", List.of(List.of(0.0), List.of(1.0)));
        String dataset = data.save("data-owner", new StackElement(ElementType.DATASET, null, table, Map.of()),
                "dataset:xor part");
        assertTrue(dataset.startsWith("dataset:"), dataset);
        StackElement rows = data.load("data-owner", false, dataset);
        assertEquals(ElementType.DATASET, rows.type());
        assertEquals(table, rows.value());
        assertEquals(List.of("x0", "x1", "y0"), rows.meta().get("columns"));

        assertThrows(NotFoundException.class, () -> data.load("data-stranger", false, signal));
        assertThrows(NotFoundException.class, () -> data.load("data-stranger", false, dataset));
        assertEquals(table, data.load("data-stranger", true, dataset).value(), "an ADMIN loads it");
        assertEquals("data-owner", data.owner(signal));
        assertEquals("data-owner", data.owner(dataset));
        assertThrows(NotFoundException.class, () -> data.owner("signal:999999999"));
        assertThrows(NotFoundException.class, () -> data.owner("model:3"));
        assertThrows(ValidationFailedException.class, () -> data.save("data-owner",
                new StackElement(ElementType.SCALAR, null, 1.0, Map.of()), null));
        assertThrows(ValidationFailedException.class, () -> data.save("data-owner",
                new StackElement(ElementType.VECTOR, null, List.of(1.0), Map.of()), "dataset:x"));
        assertThrows(ValidationFailedException.class, () -> data.load("data-owner", false, "model:3"));
        assertThrows(ValidationFailedException.class, () -> data.load("data-owner", false, "signal:abc"));
    }

    @Test
    @TestTransaction
    void aTextFileIsTextAPictureAnImageOtherFilesAreImported() {
        user("data-files");
        StoredFile csv = files.store(new ByteArrayInputStream("a,b\n1,2\n".getBytes(StandardCharsets.UTF_8)),
                "table.csv", "text/csv", "data-files");
        StackElement text = data.load("data-files", false, "file:" + csv.id());
        assertEquals(ElementType.TEXT, text.type());
        assertEquals("a,b\n1,2\n", text.value());
        assertEquals("data-files", data.owner("file:" + csv.id()));

        StoredFile png = files.store(new ByteArrayInputStream(new byte[] {(byte) 0x89, 'P', 'N', 'G'}), "x.png",
                "image/png", "data-files");
        assertEquals("data:image/png;base64,iVBORw==", data.load("data-files", false, "file:" + png.id()).value());

        StoredFile wav = files.store(new ByteArrayInputStream(new byte[] {1, 2}), "x.wav", "audio/wav", "data-files");
        UnprocessableResultException ex = assertThrows(UnprocessableResultException.class,
                () -> data.load("data-files", false, "file:" + wav.id()));
        assertTrue(ex.getMessage().contains("import it"), ex.getMessage());
    }
}
