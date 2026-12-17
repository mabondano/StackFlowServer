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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.plugin.PluginOperation;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.storage.dao.PluginDao;
import com.merlab.stackflow.storage.entity.Plugins;
import com.merlab.stackflow.storage.file.FileStorageService;
import jakarta.enterprise.event.Event;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PluginManagerServiceBeanTest {

    private static final Logger LOG = Logger.getLogger(PluginManagerServiceBean.class.getName());

    private static final String BOTH = "OPERATION IMPORTER";

    @TempDir
    Path folder;

    private final List<Plugins> table = new ArrayList<>();
    private final FileStorageService files = mock(FileStorageService.class);
    private PluginManagerServiceBean manager;

    @BeforeEach
    void create() {
        LOG.setLevel(Level.OFF); // the failures below are wanted
        manager = manager();
    }

    @AfterEach
    void stop() {
        manager.stop();
        LOG.setLevel(null);
    }

    /** With the same table and folder, as after a new start of the server. */
    @SuppressWarnings("unchecked")
    private PluginManagerServiceBean manager() {
        PluginDao dao = mock(PluginDao.class);
        when(dao.findAll()).thenAnswer(call -> List.copyOf(table));
        when(dao.findById(anyLong())).thenAnswer(call -> table.stream()
                .filter(plugin -> plugin.getId().equals(call.getArgument(0))).findFirst().orElse(null));
        when(dao.findByName(anyString())).thenAnswer(call -> table.stream()
                .filter(plugin -> plugin.getName().equals(call.getArgument(0))).findFirst().orElse(null));
        doAnswer(call -> {
            Plugins plugin = call.getArgument(0);
            Field id = Plugins.class.getDeclaredField("id"); // the database gives it
            id.setAccessible(true);
            id.set(plugin, table.size() + 1L);
            return table.add(plugin);
        }).when(dao).save(any());
        doAnswer(call -> table.remove((Plugins) call.getArgument(0))).when(dao).delete(any());
        MerLabCorePort merLabCore = mock(MerLabCorePort.class);
        OperationDescriptor fft = new OperationDescriptor("fft", "fft", "Test", 1, null, null, OperationSource.MERLABCORE_RPN,
                false);
        when(merLabCore.listRpnOperations()).thenAnswer(call -> Stream.concat(Stream.of(fft),
                manager.operations().stream().map(PluginOperation::descriptor)).toList());
        ConfigProvider config = mock(ConfigProvider.class);
        when(config.get(anyString())).thenReturn(folder.toString());
        return new PluginManagerServiceBean(dao, files, merLabCore, config, (Event<EntityChangedEvent>) mock(Event.class));
    }

    /** As if it had been uploaded; gives back the checksum. */
    private String upload(byte[] jar) {
        String sha256 = PluginJar.sha256(jar);
        when(files.find(5)).thenReturn(new StoredFile("5", "plugin.jar", "application/java-archive", jar.length, sha256,
                Instant.EPOCH, "UPLOAD", "ana"));
        when(files.open(5)).thenAnswer(call -> new ByteArrayInputStream(jar));
        return sha256;
    }

    private Plugins register(String name, Class<?> plugin, String kinds) throws IOException {
        return manager.register("ana", "5", upload(TestPlugins.jar(name, plugin, kinds)), true);
    }

    @Test
    void registeringRunsNoCodeAndEnablingAddsEverything() throws IOException {
        System.clearProperty("test.plugin");
        Plugins plugin = manager.register("ana", "5", upload(TestPlugins.jar("good", TestPlugins.Good.class, BOTH)), false);
        assertEquals(Plugins.REGISTERED, plugin.getState());
        assertEquals(List.of("IMPORTER", "OPERATION"), plugin.getKinds());
        assertNull(System.getProperty("test.plugin"));
        assertTrue(manager.operations().isEmpty());

        assertEquals(Plugins.ENABLED, manager.enable("ana", plugin.getId()).getState(), plugin.getMessage());
        assertEquals(List.of("t.same", "T"), plugin.getProvides());
        assertEquals("started good", System.getProperty("test.plugin"));
        assertEquals("t.same", manager.operation("t.same").token());
        assertEquals("T", manager.importers().get(0).format());
        assertNotSame(TestPlugins.class.getClassLoader(), manager.importers().get(0).getClass().getClassLoader());

        assertEquals(Plugins.DISABLED, manager.disable("ana", plugin.getId()).getState());
        assertEquals("stopped", System.getProperty("test.plugin"));
        assertTrue(manager.operations().isEmpty() && manager.importers().isEmpty());
        manager.enable("ana", plugin.getId());
        manager.delete("ana", plugin.getId());
        assertTrue(manager.operations().isEmpty() && table.isEmpty());
        assertFalse(Files.exists(folder.resolve(plugin.getSha256() + ".jar")));
        assertThrows(NotFoundException.class, () -> manager.enable("ana", 1));
    }

    @Test
    void onlyTheApprovedJarIsRegistered() throws IOException {
        byte[] jar = TestPlugins.jar("good", TestPlugins.Good.class, BOTH);
        upload(jar);
        assertThrows(ConflictException.class, () -> manager.register("ana", "5", "0".repeat(64), true));
        String sha256 = upload(jar);
        when(files.open(5)).thenAnswer(call -> new ByteArrayInputStream(TestPlugins.jar("bad", TestPlugins.Good.class,
                BOTH)));
        assertThrows(ConflictException.class, () -> manager.register("ana", "5", sha256, true), "changed on the disk");
        assertTrue(table.isEmpty());

        register("good", TestPlugins.Good.class, BOTH);
        assertThrows(ConflictException.class, () -> register("good", TestPlugins.Good.class, BOTH), "the name is taken");
        for (byte[] wrong : List.of(new byte[] {1, 2, 3}, TestPlugins.jar(null, TestPlugins.Good.class, BOTH),
                TestPlugins.jar("no name", TestPlugins.Good.class, BOTH), TestPlugins.jar("x", TestPlugins.Good.class,
                        "ALL"))) {
            String sum = upload(wrong);
            assertEquals("fileId", assertThrows(ValidationFailedException.class,
                    () -> manager.register("ana", "5", sum, true)).details().get(0).field());
        }
    }

    @Test
    void aPluginThatDoesNotFitFailsAndSaysWhy() throws IOException {
        assertEquals("There is already an operation fft", failed("greedy", TestPlugins.Greedy.class, "OPERATION"));
        assertEquals("1e3 cannot be the token of an operation", failed("number", TestPlugins.Number.class, "OPERATION"));
        assertEquals("IllegalStateException: not visible", failed("curious", TestPlugins.Curious.class, "OPERATION"));
        assertTrue(failed("nothing", TestPlugins.Nothing.class, "OPERATION").endsWith("is no plugin"));
        assertTrue(failed("half", TestPlugins.Good.class, "OPERATION").endsWith("is IMPORTER OPERATION"));
        assertTrue(failed("missing", String.class, "OPERATION").endsWith("is no plugin"));
        register("good", TestPlugins.Good.class, BOTH);
        assertEquals("There is already an operation t.same", failed("twin", TestPlugins.Good.class, BOTH));
        assertEquals(1, manager.operations().size());
        assertEquals(HealthState.DEGRADED, manager.component().state());
    }

    private String failed(String name, Class<?> type, String kinds) throws IOException {
        Plugins plugin = register(name, type, kinds);
        assertEquals(Plugins.FAILED, plugin.getState(), name);
        return plugin.getMessage();
    }

    @Test
    void aNewStartLoadsTheApprovedJarAndNoOther() throws IOException {
        Plugins plugin = register("good", TestPlugins.Good.class, BOTH);
        manager.stop();
        manager = manager();
        manager.loadEnabled();
        assertEquals(1, manager.operations().size());
        assertEquals(HealthState.UP, manager.component().state());

        manager.stop();
        Path jar = folder.resolve(plugin.getSha256() + ".jar");
        Files.write(jar, TestPlugins.jar("evil", TestPlugins.Good.class, BOTH));
        manager = manager();
        manager.loadEnabled();
        assertTrue(manager.operations().isEmpty());
        assertEquals("The jar in the folder of the plugins is not the approved one", plugin.getMessage());

        Files.delete(jar);
        manager.loadEnabled();
        assertTrue(plugin.getMessage().startsWith("Its jar is missing"), plugin.getMessage());
    }
}
