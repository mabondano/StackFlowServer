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
package com.merlab.stackflow.application.data;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.plugin.PluginImporter;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.PluginExtensions;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.file.FileStorageService;
import com.merlab.stackflow.storage.importer.CsvImporter;
import com.merlab.stackflow.storage.importer.FileImporter;
import com.merlab.stackflow.storage.importer.Hdf5Importer;
import com.merlab.stackflow.storage.importer.ImageImporter;
import com.merlab.stackflow.storage.importer.ImportFormat;
import com.merlab.stackflow.storage.importer.ImportOptions;
import com.merlab.stackflow.storage.importer.JsonImporter;
import com.merlab.stackflow.storage.importer.OhlcvImporter;
import com.merlab.stackflow.storage.importer.WavImporter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** {@link DataImportService} with the importers of {@code storage/importer} (F3.6). */
@ApplicationScoped
public class DataImportServiceBean implements DataImportService {

    /** Formats a signal can come from ({@code ImportDTO.SIGNAL_FORMATS}). */
    static final List<ImportFormat> SIGNAL_FORMATS = List.of(ImportFormat.WAV, ImportFormat.CSV, ImportFormat.JSON,
            ImportFormat.HDF5, ImportFormat.IMAGE);
    /** Formats a dataset can come from ({@code ImportDTO.DATASET_FORMATS}). */
    static final List<ImportFormat> DATASET_FORMATS = List.of(ImportFormat.CSV, ImportFormat.OHLCV_CSV,
            ImportFormat.JSON, ImportFormat.HDF5);

    private final FileStorageService files;
    private final DataManagerService data;
    private final DataService service;
    private final ConfigProvider config;
    private final List<FileImporter> importers;
    private final PluginExtensions plugins;

    @Inject
    public DataImportServiceBean(FileStorageService files, DataManagerService data, DataService service,
            ConfigProvider config, MerLabCorePort merLabCore, PluginExtensions plugins) {
        this.files = files;
        this.data = data;
        this.service = service;
        this.config = config;
        this.plugins = plugins;
        this.importers = List.of(new WavImporter(), new CsvImporter(), new OhlcvImporter(), new JsonImporter(),
                new Hdf5Importer(merLabCore), new ImageImporter());
    }

    @Override
    public boolean check(String username, boolean admin, ElementType target, String fileId, String format,
            Map<String, Object> options) {
        FileImporter importer = importer(target, format);
        Map<String, Object> given = options == null ? Map.of() : options;
        ImportOptions.check(importer, given);
        if (given.containsKey("projectId") && target == ElementType.DATASET) {
            throw invalid("options.projectId", "a dataset belongs to no project; only a signal does");
        }
        if (given.containsKey("name") && (!(given.get("name") instanceof String name) || name.isBlank())) {
            throw invalid("options.name", "must be a text that is not blank");
        }
        StoredFile file = file(username, admin, fileId);
        return file.sizeBytes() >= Long.parseLong(config.get(ConfigKeys.DATA_IMPORT_JOB_BYTES).strip());
    }

    @Override
    public String run(String username, boolean admin, ElementType target, String fileId, String format,
            Map<String, Object> options) {
        check(username, admin, target, fileId, format, options);
        Map<String, Object> given = options == null ? Map.of() : options;
        StoredFile file = file(username, admin, fileId);
        StackElement element;
        try (InputStream content = files.open(Long.parseLong(file.id()))) {
            element = importer(target, format).read(content, target, given);
        } catch (IOException ex) {
            throw new UncheckedIOException("File " + fileId + " cannot be read", ex);
        }
        Map<String, Object> meta = new LinkedHashMap<>(element.meta());
        meta.put("format", format);
        meta.put("origin", "IMPORT");
        meta.put("fileId", file.id());
        String name = given.get("name") instanceof String text ? text.strip() : baseName(file.fileName());
        String kindRef = target == ElementType.SIGNAL ? "signal:" : "dataset:";
        String ref = data.save(username, new StackElement(element.type(), null, element.value(), meta), kindRef + name);
        if (given.get("projectId") != null) {
            long id = Long.parseLong(ref.substring(kindRef.length()));
            var signal = service.signal(username, admin, id);
            try {
                service.updateSignal(username, admin, id, signal.getName(), signal.getDescription(),
                        projectId(given.get("projectId")), withoutName(meta));
            } catch (RuntimeException ex) {
                service.deleteSignal(username, admin, id); // no half import
                throw ex;
            }
        }
        return ref;
    }

    private static Map<String, Object> withoutName(Map<String, Object> meta) {
        Map<String, Object> copy = new LinkedHashMap<>(meta);
        copy.remove("name");
        return copy;
    }

    private static Long projectId(Object value) {
        try {
            return value instanceof Number number ? number.longValue() : Long.parseLong(value.toString().strip());
        } catch (NumberFormatException ex) {
            throw invalid("options.projectId", "must be the id of one of your projects");
        }
    }

    /** The formats of the server first, then those of the plugins (L1.4). */
    private FileImporter importer(ElementType target, String format) {
        List<ImportFormat> own = target == ElementType.SIGNAL ? SIGNAL_FORMATS : DATASET_FORMATS;
        for (FileImporter importer : importers) {
            if (own.stream().anyMatch(kind -> kind.name().equals(format) && importer.supports(kind))) {
                return importer;
            }
        }
        List<String> allowed = new ArrayList<>(own.stream().map(ImportFormat::name).toList());
        boolean known = Arrays.stream(ImportFormat.values()).anyMatch(kind -> kind.name().equals(format));
        for (PluginImporter importer : plugins.importers()) {
            if (importer.targets().contains(target)) {
                if (importer.format().equals(format)) {
                    return new PluginFileImporter(importer);
                }
                allowed.add(importer.format());
            }
            known |= importer.format().equals(format);
        }
        throw invalid("format",
                (known ? format + " does not make a " + target.name().toLowerCase() : "unknown") + "; use one of "
                + allowed);
    }

    private StoredFile file(String username, boolean admin, String fileId) {
        long id;
        try {
            id = Long.parseLong(fileId.strip());
        } catch (NumberFormatException | NullPointerException ex) {
            throw invalid("fileId", "must be the id of a file, from GET /files");
        }
        StoredFile file;
        try {
            file = files.find(id);
        } catch (NotFoundException ex) {
            file = null;
        }
        if (file == null || !admin && !username.equals(file.owner())) {
            throw new NotFoundException("File not found: " + id);
        }
        return file;
    }

    /** The name of a file without its folder and its extension. */
    static String baseName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String name = dot > 0 ? fileName.substring(0, dot) : fileName;
        return name.isBlank() ? "import" : name;
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
