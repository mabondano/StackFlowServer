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
package com.merlab.stackflow.adapter.jakarta.file;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** F1.3: the part with the file, read while it arrives, whatever its bytes are. */
class MultipartReaderTest {

    private static final String TYPE = "multipart/form-data; boundary=XyZ";

    private static byte[] form(byte[] file) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(("preamble\r\n--XyZ\r\nContent-Disposition: form-data; name=\"note\"\r\n\r\nhello\r\n"
                + "--XyZ\r\nContent-Disposition: form-data; name=\"file\"; filename=\"voice.wav\"\r\n"
                + "Content-Type: audio/wav\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
        out.write(file);
        out.write("\r\n--XyZ--\r\n".getBytes(StandardCharsets.ISO_8859_1));
        return out.toByteArray();
    }

    /** Hands out a few bytes at a time, as a network does. */
    private static InputStream slow(byte[] bytes) {
        return new ByteArrayInputStream(bytes) {
            @Override
            public synchronized int read(byte[] b, int off, int len) {
                return super.read(b, off, Math.min(len, 7));
            }
        };
    }

    @Test
    void theFileComesOutWhole() throws IOException {
        byte[] file = new byte[200_000];
        new Random(1).nextBytes(file);
        file[1000] = '\r'; // pieces of the boundary inside the file
        file[1001] = '\n';
        file[1002] = '-';
        file[1003] = '-';
        file[1004] = 'X';
        MultipartReader.Part part = MultipartReader.find(slow(form(file)), TYPE, "file");
        assertEquals("file", part.name());
        assertEquals("voice.wav", part.fileName());
        assertEquals("audio/wav", part.mediaType());
        assertArrayEquals(file, part.content().readAllBytes());
    }

    @Test
    void anEmptyFileAndAQuotedBoundary() throws IOException {
        MultipartReader.Part part = MultipartReader.find(new ByteArrayInputStream(form(new byte[0])),
                "multipart/form-data; boundary=\"XyZ\"", "file");
        assertEquals(0, part.content().readAllBytes().length);
        assertEquals("hello", new String(MultipartReader.find(new ByteArrayInputStream(form(new byte[0])), TYPE,
                "note").content().readAllBytes(), StandardCharsets.UTF_8));
    }

    @Test
    void noSuchPartOrABrokenBody() throws IOException {
        assertNull(MultipartReader.find(new ByteArrayInputStream(form(new byte[3])), TYPE, "other"));
        assertThrows(ValidationFailedException.class,
                () -> MultipartReader.find(new ByteArrayInputStream(new byte[3]), "multipart/form-data", "file"));
        byte[] cut = form(new byte[50]);
        byte[] half = java.util.Arrays.copyOf(cut, cut.length - 12);
        MultipartReader.Part part = MultipartReader.find(new ByteArrayInputStream(half), TYPE, "file");
        assertThrows(ValidationFailedException.class, () -> part.content().readAllBytes());
    }
}
