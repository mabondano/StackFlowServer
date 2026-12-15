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

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.storage.dao.StoredFileDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.StoredFiles;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;

@ApplicationScoped
@Transactional
public class FileStorageServiceBean implements FileStorageService {

    static final String UPLOAD = "UPLOAD";

    private static final int MAX_NAME = 255;

    /** The form of StoredFileDTO.mediaType. */
    private static final Pattern MEDIA_TYPE = Pattern.compile("[a-z0-9.+-]+/[a-zA-Z0-9.+-]+");

    private static final String ANY_TYPE = "application/octet-stream";

    private final StoredFileDao files;
    private final UserDao users;
    private final ConfigProvider config;

    @Inject
    public FileStorageServiceBean(StoredFileDao files, UserDao users, ConfigProvider config) {
        this.files = files;
        this.users = users;
        this.config = config;
    }

    @Override
    public StoredFile store(InputStream content, String fileName, String mediaType, String owner) {
        String name = name(fileName);
        String type = mediaType == null || mediaType.isBlank() ? ANY_TYPE : mediaType.strip().toLowerCase();
        if (type.indexOf(';') > 0) { // audio/wav; charset=... : only the type
            type = type.substring(0, type.indexOf(';')).strip();
        }
        if (!MEDIA_TYPE.matcher(type).matches() || type.length() > MAX_NAME) {
            throw new ValidationFailedException("Media type is not valid: " + mediaType);
        }
        Users user = users.findByUsername(owner);
        if (user == null) {
            throw new NotFoundException("User not found: " + owner);
        }
        Path folder = folder();
        Path part = null;
        try {
            Files.createDirectories(folder);
            part = Files.createTempFile(folder, "upload-", ".part");
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            long size = copy(content, part, sha, maxBytes());
            String hash = HexFormat.of().formatHex(sha.digest());
            Path target = bytes(hash);
            Files.createDirectories(target.getParent());
            if (Files.exists(target)) { // the same bytes are there already
                Files.delete(part);
            } else {
                Files.move(part, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            }
            part = null;
            StoredFiles stored = new StoredFiles(name, type, size, hash, UPLOAD, user);
            files.save(stored);
            return toDomain(stored);
        } catch (IOException ex) {
            throw new UncheckedIOException("The file could not be stored", ex);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        } finally {
            if (part != null) {
                try {
                    Files.deleteIfExists(part);
                } catch (IOException ex) {
                    // the next upload works all the same
                }
            }
        }
    }

    /** Copies at most {@code max} bytes and counts them. */
    private static long copy(InputStream content, Path part, MessageDigest sha, long max) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        long size = 0;
        try (OutputStream out = new DigestOutputStream(Files.newOutputStream(part), sha)) {
            for (int read = content.read(buffer); read >= 0; read = content.read(buffer)) {
                size += read;
                if (size > max) {
                    throw new ValidationFailedException("The file is larger than " + max + " bytes ("
                            + ConfigKeys.STORAGE_MAX_BYTES + ")");
                }
                out.write(buffer, 0, read);
            }
        }
        return size;
    }

    /** The name without folders in front; never a path on disk. */
    static String name(String fileName) {
        String name = fileName == null ? "" : fileName.strip();
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1).strip();
        if (name.isEmpty() || name.equals(".") || name.equals("..") || name.length() > MAX_NAME
                || name.chars().anyMatch(Character::isISOControl)) {
            throw new ValidationFailedException("File name is not valid: " + fileName);
        }
        return name;
    }

    @Override
    public StoredFile find(long id) {
        return toDomain(entity(id));
    }

    @Override
    public boolean exists(long id) {
        return files.findById(id) != null;
    }

    @Override
    public InputStream open(long id) {
        try {
            return Files.newInputStream(bytes(entity(id).getSha256()));
        } catch (IOException ex) {
            throw new UncheckedIOException("The bytes of file " + id + " cannot be read", ex);
        }
    }

    @Override
    public List<StoredFile> list(String owner) {
        if (owner == null) {
            return files.findAll().stream().map(FileStorageServiceBean::toDomain).toList();
        }
        Users user = users.findByUsername(owner);
        return user == null ? List.of()
                : files.findByOwner(user.getId()).stream().map(FileStorageServiceBean::toDomain).toList();
    }

    @Override
    public void delete(long id) {
        StoredFiles file = entity(id);
        files.delete(file);
        if (files.countBySha256(file.getSha256()) == 0) {
            try {
                Files.deleteIfExists(bytes(file.getSha256()));
            } catch (IOException ex) {
                throw new UncheckedIOException("The bytes of file " + id + " cannot be deleted", ex);
            }
        }
    }

    private StoredFiles entity(long id) {
        StoredFiles file = files.findById(id);
        if (file == null) {
            throw new NotFoundException("File not found: " + id);
        }
        return file;
    }

    private Path folder() {
        return Path.of(config.get(ConfigKeys.STORAGE_DIR)).toAbsolutePath().normalize();
    }

    /** {@code ab/abcd…}: the first two digits make a folder, so no folder gets too many files. */
    private Path bytes(String sha256) {
        return folder().resolve(sha256.substring(0, 2)).resolve(sha256);
    }

    private long maxBytes() {
        return Long.parseLong(config.get(ConfigKeys.STORAGE_MAX_BYTES).strip());
    }

    private static StoredFile toDomain(StoredFiles file) {
        return new StoredFile(String.valueOf(file.getId()), file.getFileName(), file.getMediaType(),
                file.getSizeBytes(), file.getSha256(), file.getCreatedAt(), file.getOrigin(),
                file.getOwner() == null ? null : file.getOwner().getUsername());
    }
}
