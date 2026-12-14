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
package com.merlab.stackflow.storage.file;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.storage.dao.StoredFileDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.StoredFiles;
import com.merlab.stackflow.storage.entity.Users;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** F1.2: the bytes on disk, named by their SHA-256; limits of size; no name becomes a path. */
@ExtendWith(MockitoExtension.class)
class FileStorageServiceBeanTest {

    /** SHA-256 of "hello". */
    private static final String HELLO = "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824";

    @TempDir
    Path dir;

    @Mock
    StoredFileDao files;

    @Mock
    UserDao users;

    @Mock
    ConfigProvider config;

    FileStorageServiceBean service;

    @BeforeEach
    void setUp() {
        lenient().when(config.get(ConfigKeys.STORAGE_DIR)).thenReturn(dir.toString()); // not every test reaches the disk
        service = new FileStorageServiceBean(files, users, config);
    }

    private static InputStream text(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    private StoredFiles storeHello(String name, String type) {
        when(config.get(ConfigKeys.STORAGE_MAX_BYTES)).thenReturn("100");
        when(users.findByUsername("ana")).thenReturn(new Users(7L, "ana", "ana@merlab.local", "x"));
        ArgumentCaptor<StoredFiles> saved = ArgumentCaptor.forClass(StoredFiles.class);
        service.store(text("hello"), name, type, "ana");
        verify(files).save(saved.capture());
        return saved.getValue();
    }

    @Test
    void theBytesAreNamedByTheirSha256() throws IOException {
        StoredFiles stored = storeHello("C:\\data\\../notes.txt", "text/plain; charset=UTF-8");
        assertEquals("notes.txt", stored.getFileName(), "folders in front of the name are dropped");
        assertEquals("text/plain", stored.getMediaType());
        assertEquals(5, stored.getSizeBytes());
        assertEquals(HELLO, stored.getSha256());
        assertEquals("UPLOAD", stored.getOrigin());
        assertEquals("ana", stored.getOwner().getUsername());
        Path bytes = dir.resolve("2c").resolve(HELLO);
        assertEquals("hello", Files.readString(bytes));
        try (Stream<Path> all = Files.walk(dir)) {
            assertEquals(1, all.filter(Files::isRegularFile).count(), "no part file is left");
        }
    }

    @Test
    void anEmptyTypeIsOctetStream() {
        assertEquals("application/octet-stream", storeHello("a.bin", " ").getMediaType());
    }

    @Test
    void wrongNamesAndTypesAreRefused() {
        for (String name : new String[] {"", "..", "a/", "x\u0000y", "a".repeat(256), null}) {
            assertThrows(ValidationFailedException.class, () -> service.store(text("x"), name, "text/plain", "ana"),
                    String.valueOf(name));
        }
        assertThrows(ValidationFailedException.class, () -> service.store(text("x"), "a.txt", "text", "ana"));
        verify(files, never()).save(any());
    }

    @Test
    void aFileLargerThanTheLimitIsRefusedAndRemoved() throws IOException {
        when(config.get(ConfigKeys.STORAGE_MAX_BYTES)).thenReturn("4");
        when(users.findByUsername("ana")).thenReturn(new Users(7L, "ana", "ana@merlab.local", "x"));
        ValidationFailedException ex = assertThrows(ValidationFailedException.class,
                () -> service.store(text("hello"), "big.txt", "text/plain", "ana"));
        assertTrue(ex.getMessage().contains(ConfigKeys.STORAGE_MAX_BYTES), ex.getMessage());
        try (Stream<Path> all = Files.walk(dir)) {
            assertEquals(0, all.filter(Files::isRegularFile).count());
        }
        verify(files, never()).save(any());
    }

    @Test
    void anUnknownUserOrFileIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.store(text("x"), "a.txt", "text/plain", "nobody"));
        assertThrows(NotFoundException.class, () -> service.find(9));
        assertThrows(NotFoundException.class, () -> service.open(9));
        assertThrows(NotFoundException.class, () -> service.delete(9));
    }

    @Test
    void aFileIsReadAndItsBytesGoWithTheLastCopy() throws IOException {
        StoredFiles stored = storeHello("hello.txt", "text/plain");
        when(files.findById(1L)).thenReturn(stored);
        StoredFile file = service.find(1);
        assertEquals("hello.txt", file.fileName());
        assertEquals("ana", file.owner());
        try (InputStream in = service.open(1)) {
            assertArrayEquals("hello".getBytes(StandardCharsets.UTF_8), in.readAllBytes());
        }
        Path bytes = dir.resolve("2c").resolve(HELLO);
        when(files.countBySha256(HELLO)).thenReturn(1L); // another file has the same bytes
        service.delete(1);
        assertTrue(Files.exists(bytes));
        when(files.countBySha256(HELLO)).thenReturn(0L);
        service.delete(1);
        assertFalse(Files.exists(bytes));
        verify(files, org.mockito.Mockito.times(2)).delete(stored);
    }

    @Test
    void theListOfOneUserOrOfAll() {
        StoredFiles orphan = new StoredFiles("x.png", "image/png", 3, HELLO, "JOB", null);
        when(files.findAll()).thenReturn(java.util.List.of(orphan));
        assertNull(service.list(null).get(0).owner());
        when(users.findByUsername("nobody")).thenReturn(null);
        assertEquals(java.util.List.of(), service.list("nobody"));
        doAnswer(call -> java.util.List.of(orphan)).when(files).findByOwner(7L);
        when(users.findByUsername("ana")).thenReturn(new Users(7L, "ana", "ana@merlab.local", "x"));
        assertEquals("x.png", service.list("ana").get(0).fileName());
    }
}
