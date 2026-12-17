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
package com.merlab.stackflow.registry.plugin;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * The jar of a plugin, read once into the memory: the bytes with the checksum are the bytes that are loaded, and the file
 * stays free. Reading it runs no code of the plugin.
 *
 * @param mainClass full name of the class of the plugin
 * @param entries   path inside the jar and content
 */
record PluginJar(String name, String version, List<String> kinds, String mainClass, String sha256,
        Map<String, byte[]> entries) {

    static final String OPERATION = "OPERATION";
    static final String IMPORTER = "IMPORTER";

    private static final String ENTRY = "Stackflow-Plugin-";
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,99}");
    private static final int VERSION_LENGTH = 50;
    private static final int MAX_UNPACKED = 200 << 20;

    /** @throws IllegalArgumentException if it is no jar of a plugin; the message says what is wrong */
    static PluginJar read(byte[] jar) {
        Map<String, byte[]> entries = unpack(jar);
        byte[] manifest = entries.get("META-INF/MANIFEST.MF");
        if (manifest == null) {
            throw new IllegalArgumentException("is no jar with a manifest");
        }
        Attributes attributes;
        try {
            attributes = new Manifest(new ByteArrayInputStream(manifest)).getMainAttributes();
        } catch (IOException e) {
            throw new IllegalArgumentException("has a manifest that cannot be read", e);
        }
        String name = needed(attributes, "Name");
        if (!NAME.matcher(name).matches()) {
            throw new IllegalArgumentException(ENTRY + "Name may have letters, digits, dots, _ and -, at most 100");
        }
        String version = attributes.getValue(ENTRY + "Version");
        if (version != null && version.length() > VERSION_LENGTH) {
            throw new IllegalArgumentException(ENTRY + "Version may have at most " + VERSION_LENGTH + " characters");
        }
        List<String> kinds = Arrays.stream(needed(attributes, "Kinds").split("[\\s,]+")).distinct().sorted().toList();
        if (!List.of(IMPORTER, OPERATION).containsAll(kinds)) {
            throw new IllegalArgumentException(ENTRY + "Kinds must be OPERATION, IMPORTER or both");
        }
        return new PluginJar(name, version, kinds, needed(attributes, "Class"), sha256(jar), entries);
    }

    private static String needed(Attributes attributes, String entry) {
        String value = attributes.getValue(ENTRY + entry);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("has no " + ENTRY + entry + " in its manifest");
        }
        return value.strip();
    }

    private static Map<String, byte[]> unpack(byte[] jar) {
        Map<String, byte[]> entries = new HashMap<>();
        int left = MAX_UNPACKED;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                byte[] content = zip.readNBytes(left + 1);
                left -= content.length;
                if (left < 0) {
                    throw new IllegalArgumentException("is too large when it is unpacked");
                }
                entries.putIfAbsent(entry.getName(), content);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("is damaged: " + e.getMessage(), e);
        }
        return entries;
    }

    static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // every JDK has it
        }
    }
}
