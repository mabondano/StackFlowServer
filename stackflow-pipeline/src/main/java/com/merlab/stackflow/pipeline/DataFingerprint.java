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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.stack.StackElement;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

/**
 * SHA-256 of stored data (GSM3.2, DISENO_GSM §5): its type, values, shape and metadata, but not its name. The same data
 * always gives the same one, so two runs show whether they have used the same. Plain Java.
 */
public final class DataFingerprint {

    private static final String NAME = "name";

    private DataFingerprint() {
    }

    /** @return 64 hexadecimal digits */
    public static String of(StackElement data) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // every Java has it
        }
        Map<String, Object> meta = new TreeMap<>(data.meta());
        meta.remove(NAME);
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(new DigestOutputStream(OutputStream.nullOutputStream(), digest)))) {
            write(out, data.type().name());
            write(out, data.value());
            write(out, meta);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    /** One letter for the kind, then the length, so that {@code [[1],[2]]} and {@code [[1,2]]} are different. */
    private static void write(DataOutputStream out, Object value) throws IOException {
        if (value instanceof Number number) {
            out.writeByte('n');
            out.writeDouble(number.doubleValue()); // 8000 and 8000.0 are the same in JSON
        } else if (value instanceof Collection<?> list) {
            out.writeByte('l');
            out.writeInt(list.size());
            for (Object one : list) {
                write(out, one);
            }
        } else if (value instanceof Map<?, ?> map) {
            Map<String, Object> sorted = new TreeMap<>();
            map.forEach((key, one) -> sorted.put(String.valueOf(key), one));
            out.writeByte('m');
            out.writeInt(sorted.size());
            for (Map.Entry<String, Object> entry : sorted.entrySet()) {
                write(out, entry.getKey());
                write(out, entry.getValue());
            }
        } else if (value == null) {
            out.writeByte('0');
        } else {
            byte[] text = value.toString().getBytes(StandardCharsets.UTF_8);
            out.writeByte(value instanceof Boolean ? 'b' : 't');
            out.writeInt(text.length);
            out.write(text);
        }
    }
}
