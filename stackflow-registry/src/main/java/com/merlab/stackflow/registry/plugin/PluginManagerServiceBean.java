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

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.domain.monitor.Component;
import com.merlab.stackflow.domain.monitor.ComponentSource;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.plugin.PluginContext;
import com.merlab.stackflow.plugin.PluginImporter;
import com.merlab.stackflow.plugin.PluginOperation;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.PluginExtensions;
import com.merlab.stackflow.storage.dao.PluginDao;
import com.merlab.stackflow.storage.entity.Plugins;
import com.merlab.stackflow.storage.file.FileStorageService;
import com.merlab.stackflow.storage.importer.ImportFormat;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** {@link PluginManagerService}. What is loaded is also what {@link PluginExtensions} offers to the rest of the server. */
@ApplicationScoped
public class PluginManagerServiceBean implements PluginManagerService, PluginExtensions, ComponentSource {

    private static final Logger LOG = Logger.getLogger(PluginManagerServiceBean.class.getName());

    private static final long MAX_BYTES = 50L << 20;
    private static final Pattern TOKEN = Pattern.compile("[^\\s'\"]{1,64}");
    private static final Pattern FORMAT = Pattern.compile("[A-Z][A-Z0-9_]{0,31}");

    /** Words of an expression that are no operations. */
    private static final Set<String> RESERVED = Set.of("pad", "true", "false", "NaN", "Infinity");

    private final PluginDao plugins;
    private final FileStorageService files;
    private final MerLabCorePort merLabCore;
    private final ConfigProvider config;
    private final Event<EntityChangedEvent> changes;

    /** Never changed, only replaced: a reader sees all or nothing of a plugin. The key is the id, in its order. */
    private volatile Map<Long, LoadedPlugin> loaded = Map.of();

    @Inject
    public PluginManagerServiceBean(PluginDao plugins, FileStorageService files, MerLabCorePort merLabCore,
            ConfigProvider config, Event<EntityChangedEvent> changes) {
        this.plugins = plugins;
        this.files = files;
        this.merLabCore = merLabCore;
        this.config = config;
        this.changes = changes;
    }

    @Override
    public List<PluginOperation> operations() {
        return loaded.values().stream().flatMap(plugin -> plugin.operations().stream()).toList();
    }

    @Override
    public List<PluginImporter> importers() {
        return loaded.values().stream().flatMap(plugin -> plugin.importers().stream()).toList();
    }

    @Override
    public List<Plugins> list() {
        return plugins.findAll();
    }

    @Override
    @Transactional
    public synchronized Plugins register(String username, String fileId, String sha256, boolean enable) {
        StoredFile file = files.find(id(fileId));
        if (!sha256.equals(file.sha256())) {
            throw new ConflictException("File " + fileId + " has another checksum; nothing was registered");
        }
        byte[] content = content(file);
        PluginJar jar;
        try {
            jar = PluginJar.read(content);
        } catch (IllegalArgumentException e) {
            throw invalid("the file " + e.getMessage());
        }
        if (!sha256.equals(jar.sha256())) {
            throw new ConflictException("File " + fileId + " was changed on the disk; nothing was registered");
        }
        if (plugins.findByName(jar.name()) != null) {
            throw new ConflictException("There is already a plugin " + jar.name() + "; delete it first");
        }
        keep(content, path(sha256));
        Plugins plugin = new Plugins(jar.name(), jar.version(), jar.kinds(), file.fileName(), sha256);
        plugins.save(plugin);
        changed(username, plugin, EntityChangedEvent.CREATE, "registered, SHA-256 " + sha256);
        return enable ? enable(username, plugin.getId()) : plugin;
    }

    @Override
    @Transactional
    public synchronized Plugins enable(String username, long id) {
        Plugins plugin = find(id);
        if (!loaded.containsKey(id)) {
            load(plugin);
            changed(username, plugin, EntityChangedEvent.UPDATE,
                    Plugins.ENABLED.equals(plugin.getState()) ? "enabled" : "could not be enabled");
        }
        return plugin;
    }

    @Override
    @Transactional
    public synchronized Plugins disable(String username, long id) {
        Plugins plugin = find(id);
        if (!Plugins.DISABLED.equals(plugin.getState())) {
            plugin.disabled();
            plugins.update(plugin);
            changed(username, plugin, EntityChangedEvent.UPDATE, "disabled");
        }
        unload(id);
        return plugin;
    }

    @Override
    @Transactional
    public synchronized void delete(String username, long id) {
        Plugins plugin = find(id);
        plugins.delete(plugin);
        changed(username, plugin, EntityChangedEvent.DELETE, "deleted");
        unload(id);
        try {
            Files.deleteIfExists(path(plugin.getSha256()));
        } catch (IOException e) {
            LOG.log(Level.WARNING, "The jar of the deleted plugin " + plugin.getName() + " stays in the folder", e);
        }
    }

    @Override
    public synchronized void loadEnabled() {
        for (Plugins plugin : plugins.findAll()) {
            boolean wanted = Plugins.ENABLED.equals(plugin.getState()) || Plugins.FAILED.equals(plugin.getState());
            if (wanted && !loaded.containsKey(plugin.getId())) {
                load(plugin);
            }
        }
    }

    @PreDestroy
    synchronized void stop() {
        List.copyOf(loaded.keySet()).forEach(this::unload);
    }

    /** Afterwards the plugin is {@code ENABLED} or {@code FAILED}, also in the database. */
    private void load(Plugins plugin) {
        LoadedPlugin ready = null;
        try {
            byte[] content = Files.readAllBytes(path(plugin.getSha256()));
            if (!plugin.getSha256().equals(PluginJar.sha256(content))) {
                throw new IllegalArgumentException("The jar in the folder of the plugins is not the approved one");
            }
            ready = LoadedPlugin.load(PluginJar.read(content), new Context(plugin.getName()));
            check(ready);
            publish(plugin.getId(), ready);
            plugin.enabled(ready.provides());
            LOG.log(Level.INFO, "Plugin {0} {1} adds {2}", new Object[] {
                plugin.getName(), plugin.getVersion(), ready.provides()});
        } catch (IOException | ReflectiveOperationException | RuntimeException | LinkageError | StackOverflowError e) {
            Throwable cause = e instanceof InvocationTargetException && e.getCause() != null ? e.getCause() : e;
            if (ready != null) {
                stop(ready);
            }
            plugin.failed(reason(cause));
            LOG.log(Level.WARNING, "Plugin " + plugin.getName() + " cannot be loaded", cause);
        }
        plugins.update(plugin);
    }

    private static String reason(Throwable cause) {
        if (cause instanceof NoSuchFileException) {
            return "Its jar is missing in the folder of the plugins; delete it and register it again";
        }
        return cause instanceof IllegalArgumentException && cause.getMessage() != null ? cause.getMessage()
                : cause.getClass().getSimpleName() + (cause.getMessage() == null ? "" : ": " + cause.getMessage());
    }

    /** A plugin only adds: nothing that is already there changes its meaning. */
    private void check(LoadedPlugin plugin) {
        Set<String> tokens = Stream.concat(merLabCore.listRpnOperations().stream(), merLabCore.listAlgorithms().stream())
                .map(OperationDescriptor::token).collect(Collectors.toCollection(HashSet::new));
        for (PluginOperation operation : plugin.operations()) {
            String token = operation.token();
            if (!TOKEN.matcher(token).matches() || RESERVED.contains(token) || isNumber(token)) {
                throw new IllegalArgumentException(token + " cannot be the token of an operation");
            }
            if (!tokens.add(token)) {
                throw new IllegalArgumentException("There is already an operation " + token);
            }
        }
        Set<String> formats = Stream.concat(Arrays.stream(ImportFormat.values()).map(Enum::name),
                importers().stream().map(PluginImporter::format)).collect(Collectors.toCollection(HashSet::new));
        for (PluginImporter importer : plugin.importers()) {
            if (importer.format() == null || !FORMAT.matcher(importer.format()).matches()) {
                throw new IllegalArgumentException(importer.format() + " cannot be the name of a format: capital letters, "
                        + "digits and _");
            }
            if (!formats.add(importer.format())) {
                throw new IllegalArgumentException("There is already a format " + importer.format());
            }
        }
    }

    private static boolean isNumber(String token) {
        try {
            Double.parseDouble(token);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void publish(long id, LoadedPlugin plugin) {
        Map<Long, LoadedPlugin> more = new TreeMap<>(loaded);
        more.put(id, plugin);
        loaded = more;
    }

    private void unload(long id) {
        LoadedPlugin plugin = loaded.get(id);
        if (plugin != null) {
            Map<Long, LoadedPlugin> fewer = new TreeMap<>(loaded);
            fewer.remove(id);
            loaded = fewer;
            stop(plugin);
        }
    }

    private static void stop(LoadedPlugin plugin) {
        try {
            plugin.plugin().stop();
        } catch (RuntimeException | LinkageError e) {
            LOG.log(Level.WARNING, plugin.plugin().getClass().getName() + " did not stop properly", e);
        }
    }

    @Override
    public Component component() {
        List<Plugins> all;
        try {
            all = plugins.findAll();
        } catch (RuntimeException e) {
            return new Component("plugins", Component.Kind.PLUGIN, HealthState.DOWN, null, "The list cannot be read", null);
        }
        long failed = all.stream().filter(plugin -> Plugins.FAILED.equals(plugin.getState())).count();
        return new Component("plugins", Component.Kind.PLUGIN, failed == 0 ? HealthState.UP : HealthState.DEGRADED, null,
                failed == 0 ? null : failed + " cannot be loaded; see GET /admin/plugins",
                Map.of("registered", "" + all.size(), "enabled", "" + loaded.size()));
    }

    private Plugins find(long id) {
        Plugins plugin = plugins.findById(id);
        if (plugin == null) {
            throw new NotFoundException("Plugin not found: " + id);
        }
        return plugin;
    }

    private byte[] content(StoredFile file) {
        if (file.sizeBytes() > MAX_BYTES) {
            throw invalid("the file is too large for a plugin: at most " + MAX_BYTES + " bytes");
        }
        try (InputStream in = files.open(Long.parseLong(file.id()))) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("File " + file.id() + " cannot be read", e);
        }
    }

    private static void keep(byte[] content, Path target) {
        try {
            Files.createDirectories(target.getParent());
            Path part = Files.createTempFile(target.getParent(), "plugin", ".part");
            try {
                Files.write(part, content);
                Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(part);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("The plugin cannot be stored", e);
        }
    }

    private Path path(String sha256) {
        return Path.of(config.get(ConfigKeys.PLUGINS_DIR)).toAbsolutePath().normalize().resolve(sha256 + ".jar");
    }

    private void changed(String by, Plugins plugin, String action, String what) {
        changes.fire(new EntityChangedEvent(by, EntityChangedEvent.PLUGIN, plugin.getId(), action,
                "Plugin " + plugin.getName() + " " + what));
    }

    private static long id(String fileId) {
        try {
            return Long.parseLong(fileId.strip());
        } catch (NumberFormatException e) {
            throw invalid("must be the id of a file, from POST /files");
        }
    }

    private static ValidationFailedException invalid(String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("fileId", message)));
    }

    private final class Context implements PluginContext {

        private final String name;
        private final Logger log;

        private Context(String name) {
            this.name = name;
            this.log = Logger.getLogger("stackflow.plugin." + name);
        }

        @Override
        public String pluginName() {
            return name;
        }

        @Override
        public void log(String message) {
            log.info(message);
        }

        @Override
        public List<StackElement> apply(String token, StackElement... inputs) {
            return merLabCore.applyRpn(token, List.of(inputs));
        }
    }
}
