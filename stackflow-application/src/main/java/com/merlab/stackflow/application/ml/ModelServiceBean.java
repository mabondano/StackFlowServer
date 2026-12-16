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
package com.merlab.stackflow.application.ml;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.storage.dao.ModelDao;
import com.merlab.stackflow.storage.dao.StoredFileDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.ModelFiles;
import com.merlab.stackflow.storage.entity.Models;
import com.merlab.stackflow.storage.entity.StoredFiles;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Map;

@ApplicationScoped
@Transactional
public class ModelServiceBean implements ModelService {

    private static final String MERLABCORE = "MERLABCORE";

    private final ModelDao models;
    private final StoredFileDao files;
    private final UserDao users;
    private final MLCoreService merLabCore;

    @Inject
    public ModelServiceBean(ModelDao models, StoredFileDao files, UserDao users, MLCoreService merLabCore) {
        this.models = models;
        this.files = files;
        this.users = users;
        this.merLabCore = merLabCore;
    }

    @Override
    public List<Models> list(String username, boolean admin) {
        return admin ? models.findAll() : models.findByUser(user(username).getId());
    }

    @Override
    public Models get(String username, boolean admin, long id) {
        Models model = models.findById(id);
        if (model == null || !admin && !mine(model.getUser(), username)) {
            throw new NotFoundException("Model not found: " + id);
        }
        return model;
    }

    @Override
    public Models create(String username, Content content) {
        Models model = new Models(user(username), content.name().strip(), content.origin(), algorithm(content));
        model.setDescription(content.description());
        models.save(model);
        return model;
    }

    @Override
    public Models update(String username, boolean admin, long id, Content content) {
        Models model = get(username, admin, id);
        if (!model.getOrigin().equals(content.origin())) {
            throw new ConflictException("The origin of model " + id + " is " + model.getOrigin() + " and cannot change");
        }
        models.lock(model); // a training may end at the same time
        model.setAlgorithm(algorithm(content));
        model.setName(content.name().strip());
        model.setDescription(content.description());
        models.update(model);
        return model;
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        models.delete(get(username, admin, id));
    }

    @Override
    public List<ModelFiles> files(String username, boolean admin, long id) {
        return models.files(get(username, admin, id).getId());
    }

    @Override
    public ModelFiles attach(String username, boolean admin, long id, String fileId, String format, Integer version) {
        Models model = get(username, admin, id);
        StoredFiles file = file(fileId);
        if (file == null || !admin && !mine(file.getOwner(), username)) {
            throw invalid("fileId", "you have no file " + fileId);
        }
        if (version != null && (model.getVersion() == null || version > model.getVersion())) {
            throw invalid("version", "the model has no version " + version);
        }
        ModelFiles link = new ModelFiles(id, version == null ? model.getVersion() : version, format, file);
        models.saveFile(link);
        return link;
    }

    @Override
    public boolean startTraining(long id) {
        return models.startTraining(id);
    }

    @Override
    public int trained(long id, long fileId, String format, Map<String, Double> metrics) {
        Models model = models.findById(id);
        if (model == null) {
            throw new NotFoundException("Model " + id + " was deleted while it was being trained");
        }
        models.lock(model);
        model.setVersion(model.getVersion() == null ? 1 : model.getVersion() + 1);
        model.setStatus("READY");
        model.setMetricsJson(metrics.isEmpty() ? null : DataManagerServiceBean.write(metrics));
        models.update(model);
        models.saveFile(new ModelFiles(id, model.getVersion(), format, files.findById(fileId)));
        return model.getVersion();
    }

    @Override
    public void trainingFailed(long id) {
        models.failTrainings(id);
    }

    @Override
    public void closeLeftBehind() {
        models.failTrainings(null);
    }

    private StoredFiles file(String id) {
        try {
            return files.findById(Long.valueOf(id));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** ModelForge knows its own types, so only those of MerLabCore are checked. */
    private String algorithm(Content content) {
        String id = content.algorithm().strip();
        if (!MERLABCORE.equals(content.origin())) {
            return id;
        }
        try {
            CatalogEntry entry = merLabCore.algorithm(id);
            if (entry.kind() == CatalogEntry.Kind.ALGORITHM) {
                return entry.id();
            }
        } catch (NotFoundException e) {
            // the same answer as for a component
        }
        throw invalid("algorithm", "MerLabCore has no algorithm " + id + "; see GET /ml/algorithms");
    }

    private static boolean mine(Users owner, String username) {
        return owner != null && owner.getUsername().equals(username);
    }

    private Users user(String username) {
        Users user = users.findByUsername(username);
        if (user == null) {
            throw new NotFoundException("User not found: " + username);
        }
        return user;
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
