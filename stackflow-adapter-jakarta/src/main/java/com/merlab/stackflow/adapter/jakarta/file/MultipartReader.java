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

import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads one part of a {@code multipart/form-data} body while it arrives (F1.3), so a large file is never held in
 * memory. Pure Java: Jakarta REST 3.1 has {@code EntityPart} for this, but Quarkus REST does not support it.
 */
final class MultipartReader {

    /** The part that was found: its name, file name, type and bytes; the bytes end at the next boundary. */
    record Part(String name, String fileName, String mediaType, InputStream content) {
    }

    private static final Pattern BOUNDARY = Pattern.compile("(?i)boundary=(?:\"([^\"]+)\"|([^;\\s]+))");
    private static final Pattern NAME = Pattern.compile("(?i)(?:^|;)\\s*name=\"([^\"]*)\"");
    private static final Pattern FILE_NAME = Pattern.compile("(?i)(?:^|;)\\s*filename=\"([^\"]*)\"");
    private static final int MAX_HEADERS = 16 * 1024;

    private final InputStream in;
    private final byte[] delimiter;
    private final byte[] buffer = new byte[64 * 1024];
    private int start;
    private int end;
    private boolean eof;

    private MultipartReader(InputStream in, byte[] delimiter) {
        this.in = in;
        this.delimiter = delimiter;
    }

    /**
     * The first part with this name.
     *
     * @param contentType the header {@code Content-Type}, with the boundary
     * @return the part, or {@code null} if the form has none with this name
     */
    static Part find(InputStream body, String contentType, String name) throws IOException {
        Matcher boundary = BOUNDARY.matcher(contentType == null ? "" : contentType);
        if (!boundary.find()) {
            throw new ValidationFailedException("The body needs Content-Type multipart/form-data with a boundary");
        }
        String text = boundary.group(1) != null ? boundary.group(1) : boundary.group(2);
        MultipartReader reader = new MultipartReader(body, ("\r\n--" + text).getBytes(StandardCharsets.ISO_8859_1));
        System.arraycopy(new byte[] {'\r', '\n'}, 0, reader.buffer, 0, 2); // the first boundary has no line before it
        reader.end = 2;
        reader.drain(); // the preamble
        while (reader.nextPart()) {
            String headers = reader.headers();
            Part part = part(headers, reader);
            if (name.equals(part.name())) {
                return part;
            }
            part.content().transferTo(OutputStreamNull.INSTANCE);
        }
        return null;
    }

    private static Part part(String headers, MultipartReader reader) {
        String disposition = "";
        String type = null;
        for (String line : headers.split("\r\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                String key = line.substring(0, colon).strip().toLowerCase(Locale.ROOT);
                String value = line.substring(colon + 1).strip();
                if (key.equals("content-disposition")) {
                    disposition = value;
                } else if (key.equals("content-type")) {
                    type = value;
                }
            }
        }
        Matcher name = NAME.matcher(disposition);
        Matcher fileName = FILE_NAME.matcher(disposition);
        return new Part(name.find() ? name.group(1) : "", fileName.find() ? fileName.group(1) : null, type,
                reader.new PartStream());
    }

    /** After a boundary: {@code true} if a part follows, {@code false} at the end of the form. */
    private boolean nextPart() throws IOException {
        if (!fill(2)) {
            return false;
        }
        if (buffer[start] == '-' && buffer[start + 1] == '-') {
            return false;
        }
        while (fill(1)) { // the rest of the boundary line
            if (buffer[start++] == '\n') {
                return true;
            }
        }
        return false;
    }

    private String headers() throws IOException {
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        int last = 0; // the last four bytes
        while (fill(1)) {
            byte next = buffer[start++];
            text.write(next);
            if (text.size() > MAX_HEADERS) {
                throw new ValidationFailedException("The headers of a part are too long");
            }
            last = last << 8 | next & 0xff;
            if (last == 0x0d0a0d0a) { // CR LF CR LF
                return new String(text.toByteArray(), 0, text.size() - 4, StandardCharsets.UTF_8);
            }
        }
        throw new ValidationFailedException("The multipart body ends inside the headers of a part");
    }

    private void drain() throws IOException {
        new PartStream().transferTo(OutputStreamNull.INSTANCE);
    }

    /** At least {@code count} bytes from {@code start} on, if the body has them. */
    private boolean fill(int count) throws IOException {
        while (end - start < count && !eof) {
            if (start > 0) {
                System.arraycopy(buffer, start, buffer, 0, end - start);
                end -= start;
                start = 0;
            }
            int read = in.read(buffer, end, buffer.length - end);
            if (read < 0) {
                eof = true;
            } else {
                end += read;
            }
        }
        return end - start >= count;
    }

    /** The bytes of one part, up to the next boundary. */
    private final class PartStream extends InputStream {

        private boolean done;

        @Override
        public int read() throws IOException {
            byte[] one = new byte[1];
            return read(one, 0, 1) < 0 ? -1 : one[0] & 0xff;
        }

        @Override
        public int read(byte[] target, int offset, int length) throws IOException {
            if (done) {
                return -1;
            }
            while (true) {
                fill(delimiter.length);
                int found = indexOf();
                if (found == start) {
                    start += delimiter.length;
                    done = true;
                    return -1;
                }
                int safe = found >= 0 ? found - start : end - start - (delimiter.length - 1);
                if (safe > 0) {
                    int count = Math.min(safe, length);
                    System.arraycopy(buffer, start, target, offset, count);
                    start += count;
                    return count;
                }
                if (eof) {
                    throw new ValidationFailedException("The multipart body ends without its last boundary");
                }
                if (start == 0 && end == buffer.length) {
                    throw new IllegalStateException("buffer too small");
                }
                fill(end - start + 1);
            }
        }

        private int indexOf() {
            outer:
            for (int i = start; i <= end - delimiter.length; i++) {
                for (int j = 0; j < delimiter.length; j++) {
                    if (buffer[i + j] != delimiter[j]) {
                        continue outer;
                    }
                }
                return i;
            }
            return -1;
        }
    }

    /** Throws away what is written to it. */
    private static final class OutputStreamNull extends java.io.OutputStream {

        static final OutputStreamNull INSTANCE = new OutputStreamNull();

        @Override
        public void write(int b) {
        }

        @Override
        public void write(byte[] b, int off, int len) {
        }
    }
}
