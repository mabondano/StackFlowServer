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
package com.merlab.stackflow.storage.data;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MemoryBudget;
import com.merlab.stackflow.storage.dao.DatasetDao;
import com.merlab.stackflow.storage.dao.SignalDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Datasets;
import com.merlab.stackflow.storage.entity.Signals;
import com.merlab.stackflow.storage.entity.Users;
import com.merlab.stackflow.storage.file.FileStorageService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@ApplicationScoped
@Transactional
public class DataManagerServiceBean implements DataManagerService {

    static final String SIGNAL = "signal:";
    static final String DATASET = "dataset:";
    static final String FILE = "file:";
    private static final String ADMIN = "ADMIN";

    /** Files that load as text, besides {@code text/*}. */
    private static final Set<String> TEXT_TYPES = Set.of("application/json", "application/csv", "application/xml");

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int MAX_NAME = 150;

    private final SignalDao signals;
    private final DatasetDao datasets;
    private final FileStorageService files;
    private final UserDao users;
    private final MemoryBudget memory;

    @Inject
    public DataManagerServiceBean(SignalDao signals, DatasetDao datasets, FileStorageService files, UserDao users,
            MemoryBudget memory) {
        this.signals = signals;
        this.datasets = datasets;
        this.files = files;
        this.users = users;
        this.memory = memory;
    }

    @Override
    public StackElement load(String username, String ref) {
        Users user = username == null ? null : users.findByUsername(username);
        return load(username, user != null
                && user.getRolesList().stream().anyMatch(role -> ADMIN.equals(role.getName())), ref);
    }

    @Override
    public StackElement load(String username, boolean admin, String ref) {
        String text = ref == null ? "" : ref.strip();
        if (text.startsWith(SIGNAL)) {
            return signal(username, admin, id(text, SIGNAL), text);
        }
        if (text.startsWith(DATASET)) {
            return dataset(username, admin, id(text, DATASET), text);
        }
        if (text.startsWith(FILE)) {
            return file(username, admin, id(text, FILE), text);
        }
        throw new ValidationFailedException("A reference is signal:<id>, dataset:<id> or file:<id>, not " + ref);
    }

    @Override
    public String owner(String ref) {
        DataOwner owner = find(ref);
        if (owner == null) {
            throw new NotFoundException("Stored data not found: " + ref);
        }
        return owner.username();
    }

    @Override
    public DataOwner findOwner(String ref) {
        try {
            return find(ref);
        } catch (ValidationFailedException e) { // a number that is too large
            return null;
        }
    }

    private DataOwner find(String ref) {
        String text = ref == null ? "" : ref.strip();
        if (text.startsWith(SIGNAL)) {
            Signals signal = signals.findById(id(text, SIGNAL));
            return signal == null ? null : new DataOwner(name(signal.getUser()));
        }
        if (text.startsWith(DATASET)) {
            Datasets dataset = datasets.findById(id(text, DATASET));
            return dataset == null ? null : new DataOwner(name(dataset.getUser()));
        }
        if (text.startsWith(FILE)) {
            long id = id(text, FILE);
            return files.exists(id) ? new DataOwner(files.find(id).owner()) : null;
        }
        return null;
    }

    private static String name(Users user) {
        return user == null ? null : user.getUsername();
    }

    private StackElement signal(String username, boolean admin, long id, String ref) {
        Signals signal = signals.findById(id);
        if (signal == null || !mine(signal.getUser(), username, admin)) {
            throw new NotFoundException("Signal not found: " + id);
        }
        try (MemoryBudget.Reservation reserved = memory.reserve(signal.getLength() * Double.BYTES, ref)) {
            Map<String, Object> meta = new LinkedHashMap<>(object(signal.getMetaJson()));
            meta.putIfAbsent("name", signal.getName());
            return new StackElement(ElementType.SIGNAL, null, signals.values(id, 0, (int) signal.getLength()), meta);
        }
    }

    private StackElement dataset(String username, boolean admin, long id, String ref) {
        Datasets dataset = datasets.findById(id);
        if (dataset == null || !mine(dataset.getUser(), username, admin)) {
            throw new NotFoundException("Dataset not found: " + id);
        }
        List<String> columns = columns(dataset);
        long bytes = dataset.getRowCount() * columns.size() * Double.BYTES;
        try (MemoryBudget.Reservation reserved = memory.reserve(bytes, ref)) {
            Object marked = object(dataset.getMetadata()).get("targets");
            List<String> targets = marked instanceof List<?> list ? list.stream().map(String::valueOf).toList()
                    : List.of(columns.get(columns.size() - 1)); // without a mark: the last column, as in a CSV
            List<List<Double>> inputs = new ArrayList<>();
            List<List<Double>> outputs = new ArrayList<>();
            for (List<Double> row : datasets.rows(id, columns.size(), 0, (int) dataset.getRowCount())) {
                List<Double> in = new ArrayList<>();
                List<Double> out = new ArrayList<>();
                for (int c = 0; c < columns.size(); c++) {
                    (targets.contains(columns.get(c)) ? out : in).add(row.get(c));
                }
                inputs.add(in);
                outputs.add(out);
            }
            return new StackElement(ElementType.DATASET, null, Map.of("inputs", inputs, "targets", outputs),
                    Map.of("name", dataset.getName(), "columns", columns, "targets", targets));
        }
    }

    private StackElement file(String username, boolean admin, long id, String ref) {
        StoredFile file = files.find(id);
        if (!admin && !username.equals(file.owner())) {
            throw new NotFoundException("File not found: " + id);
        }
        String type = file.mediaType();
        boolean text = type.startsWith("text/") || TEXT_TYPES.contains(type);
        if (!text && !type.startsWith("image/")) {
            throw new UnprocessableResultException(ref + " is " + type + "; import it into a signal or a dataset "
                    + "first", null);
        }
        try (MemoryBudget.Reservation reserved = memory.reserve(file.sizeBytes() * (text ? 2 : 3), ref);
                InputStream in = files.open(id)) {
            byte[] bytes = in.readAllBytes();
            Map<String, Object> meta = Map.of("name", file.fileName(), "mediaType", type);
            return text ? new StackElement(ElementType.TEXT, null, new String(bytes, StandardCharsets.UTF_8), meta)
                    : new StackElement(ElementType.IMAGE, null,
                            "data:" + type + ";base64," + Base64.getEncoder().encodeToString(bytes), meta);
        } catch (IOException ex) {
            throw new UncheckedIOException("The bytes of file " + id + " cannot be read", ex);
        }
    }

    /** Where a dataset can come from (V013). */
    private static final List<String> ORIGINS = List.of("IMPORT", "DB", "JOB");

    @Override
    public String save(String username, StackElement element, String target) {
        String goal = target == null ? "" : target.strip();
        boolean signal = element.type() == ElementType.SIGNAL || element.type() == ElementType.VECTOR;
        if (element.isReference() || !signal && element.type() != ElementType.DATASET) {
            throw new ValidationFailedException("Only a signal, a vector or a dataset with values can be saved, not "
                    + (element.isReference() ? element.ref() : element.type()));
        }
        String kind = signal ? SIGNAL : DATASET;
        if (!goal.isEmpty() && !goal.startsWith(kind)) {
            throw new ValidationFailedException("A " + element.type() + " is saved as " + kind + "<name>, not " + target);
        }
        String name = goal.isEmpty() ? null : goal.substring(kind.length()).strip();
        Map<String, Object> meta = new LinkedHashMap<>(element.meta());
        if (name != null && !name.isEmpty()) {
            meta.put("name", name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name);
        }
        if (signal) {
            return signals.save(username, new StackElement(ElementType.SIGNAL, null, element.value(), meta));
        }
        return saveDataset(username, element, meta);
    }

    @SuppressWarnings("unchecked") // StackElement has checked the form of a dataset: inputs and targets, as tables
    private String saveDataset(String username, StackElement element, Map<String, Object> meta) {
        Users owner = users.findByUsername(username);
        if (owner == null) {
            throw new NotFoundException("User not found: " + username);
        }
        Map<String, List<List<Double>>> value = (Map<String, List<List<Double>>>) element.value();
        List<List<Double>> inputs = value.get("inputs");
        List<List<Double>> targets = value.get("targets");
        int in = inputs.get(0).size();
        int out = targets.get(0).size();
        List<String> columns = new ArrayList<>();
        for (int c = 0; c < in; c++) {
            columns.add("x" + c);
        }
        for (int c = 0; c < out; c++) {
            columns.add("y" + c);
        }
        List<List<Double>> rows = new ArrayList<>(inputs.size());
        for (int r = 0; r < inputs.size(); r++) {
            if (inputs.get(r).size() != in || targets.get(r).size() != out) {
                throw new ValidationFailedException("Every row of a dataset needs " + in + " inputs and " + out
                        + " targets; row " + r + " has others");
            }
            List<Double> row = new ArrayList<>(inputs.get(r));
            row.addAll(targets.get(r));
            rows.add(row);
        }
        if (meta.get("columns") instanceof List<?> names && names.size() == columns.size()
                && names.stream().allMatch(String.class::isInstance)) {
            columns = (List<String>) names; // an import keeps the names of its file
        }
        String name = meta.get("name") instanceof String text && !text.isBlank() ? text : "dataset";
        String origin = meta.get("origin") instanceof String text && ORIGINS.contains(text) ? text : "JOB";
        String format = meta.get("format") instanceof String text ? text : null;
        Datasets dataset = new Datasets(owner, name, write(columns), rows.size(), format, origin);
        dataset.setMetadata(write(Map.of("targets", columns.subList(in, columns.size()))));
        datasets.save(dataset, rows);
        return DATASET + dataset.getId();
    }

    /** The names of the columns of a dataset. */
    public static List<String> columns(Datasets dataset) {
        try {
            return dataset.getColumnsJson() == null ? List.of()
                    : JSON.readValue(dataset.getColumnsJson(), new TypeReference<List<String>>() {
                    });
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("columns_json of dataset " + dataset.getId(), ex);
        }
    }

    /** The JSON object, or an empty map. */
    public static Map<String, Object> object(String json) {
        try {
            return json == null || json.isBlank() ? Map.of()
                    : JSON.readValue(json, new TypeReference<Map<String, Object>>() {
                    });
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("not a JSON object: " + json, ex);
        }
    }

    /** A list of JSON objects; empty without one. */
    public static List<Map<String, Object>> list(String json) {
        try {
            return json == null || json.isBlank() ? List.of()
                    : JSON.readValue(json, new TypeReference<List<Map<String, Object>>>() {
                    });
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("not a JSON list of objects: " + json, ex);
        }
    }

    /** The value as JSON text. */
    public static String write(Object value) {
        try {
            return JSON.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static boolean mine(Users owner, String username, boolean admin) {
        return admin || owner != null && owner.getUsername().equals(username);
    }

    private static long id(String ref, String prefix) {
        try {
            long id = Long.parseLong(ref.substring(prefix.length()).strip());
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ex) {
            // the message below
        }
        throw new ValidationFailedException("Not a valid reference: " + ref + "; expected " + prefix + "<id>");
    }
}
