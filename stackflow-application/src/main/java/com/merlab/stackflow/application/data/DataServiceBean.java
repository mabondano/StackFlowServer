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

import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.storage.dao.DatasetDao;
import com.merlab.stackflow.storage.dao.SignalDao;
import com.merlab.stackflow.storage.dao.SignalGroupDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.Datasets;
import com.merlab.stackflow.storage.entity.SignalGroups;
import com.merlab.stackflow.storage.entity.Signals;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
@Transactional
public class DataServiceBean implements DataService {

    private final SignalDao signals;
    private final SignalGroupDao groups;
    private final DatasetDao datasets;
    private final UserDao users;
    private final ProjectService projects;

    @Inject
    public DataServiceBean(SignalDao signals, SignalGroupDao groups, DatasetDao datasets, UserDao users,
            ProjectService projects) {
        this.signals = signals;
        this.groups = groups;
        this.datasets = datasets;
        this.users = users;
        this.projects = projects;
    }

    @Override
    public List<Signals> signals(String username, boolean admin) {
        return admin ? signals.findAll() : signals.findByUser(user(username).getId());
    }

    @Override
    public Signals signal(String username, boolean admin, long id) {
        Signals signal = signals.findById(id);
        if (signal == null || !mine(signal.getUser(), username, admin)) {
            throw new NotFoundException("Signal not found: " + id);
        }
        return signal;
    }

    @Override
    public Signals createSignal(String username, boolean admin, String name, String description, Long projectId,
            Map<String, Object> meta) {
        Map<String, Object> all = new LinkedHashMap<>(meta == null ? Map.of() : meta);
        all.put("name", name);
        String ref = signals.save(username, new StackElement(ElementType.SIGNAL, null, List.of(), all));
        Signals signal = signals.findById(Long.parseLong(ref.substring("signal:".length())));
        change(username, admin, signal, name, description, projectId, meta);
        return signal;
    }

    @Override
    public Signals updateSignal(String username, boolean admin, long id, String name, String description,
            Long projectId, Map<String, Object> meta) {
        Signals signal = signal(username, admin, id);
        change(username, admin, signal, name, description, projectId, meta);
        return signal;
    }

    private void change(String username, boolean admin, Signals signal, String name, String description,
            Long projectId, Map<String, Object> meta) {
        signal.setName(name);
        signal.setDescription(description);
        signal.setProject(projectId == null ? null : projects.get(username, admin, projectId)); // 404 if not visible
        Map<String, Object> rest = new LinkedHashMap<>(meta == null ? Map.of() : meta);
        rest.remove("name");
        signal.setMetaJson(rest.isEmpty() ? null : DataManagerServiceBean.write(rest));
        signals.update(signal);
    }

    @Override
    public void deleteSignal(String username, boolean admin, long id) {
        signals.delete(signal(username, admin, id));
    }

    @Override
    public List<Double> values(String username, boolean admin, long id, long offset, int limit) {
        return signals.values(signal(username, admin, id).getId(), offset, limit);
    }

    @Override
    public List<SignalGroups> groups(String username, boolean admin) {
        List<SignalGroups> found = admin ? groups.findAll() : groups.findByUser(user(username).getId());
        found.forEach(group -> group.getSignals().size()); // loaded here, read after the transaction
        return found;
    }

    @Override
    public SignalGroups group(String username, boolean admin, long id) {
        SignalGroups group = groups.findById(id);
        if (group == null || !mine(group.getUser(), username, admin)) {
            throw new NotFoundException("Signal group not found: " + id);
        }
        group.getSignals().size();
        return group;
    }

    @Override
    public SignalGroups createGroup(String username, String name, String description) {
        SignalGroups group = new SignalGroups(user(username), name, description);
        groups.save(group);
        group.getSignals().size(); // save reads the group back: load its (no) signals before the transaction ends
        return group;
    }

    @Override
    public SignalGroups updateGroup(String username, boolean admin, long id, String name, String description) {
        SignalGroups group = group(username, admin, id);
        group.setName(name);
        group.setDescription(description);
        groups.update(group);
        return group;
    }

    @Override
    public void deleteGroup(String username, boolean admin, long id) {
        groups.delete(group(username, admin, id));
    }

    @Override
    public SignalGroups addSignal(String username, boolean admin, long id, long signalId) {
        SignalGroups group = group(username, admin, id);
        Signals signal = signal(username, admin, signalId);
        if (!group.getSignals().contains(signal)) {
            group.getSignals().add(signal);
            groups.update(group);
        }
        return group;
    }

    @Override
    public SignalGroups removeSignal(String username, boolean admin, long id, long signalId) {
        SignalGroups group = group(username, admin, id);
        if (!group.getSignals().removeIf(signal -> signal.getId() == signalId)) {
            throw new NotFoundException("Signal " + signalId + " is not in signal group " + id);
        }
        groups.update(group);
        return group;
    }

    @Override
    public List<Datasets> datasets(String username, boolean admin) {
        return admin ? datasets.findAll() : datasets.findByUser(user(username).getId());
    }

    @Override
    public Datasets dataset(String username, boolean admin, long id) {
        Datasets dataset = datasets.findById(id);
        if (dataset == null || !mine(dataset.getUser(), username, admin)) {
            throw new NotFoundException("Dataset not found: " + id);
        }
        return dataset;
    }

    @Override
    public Datasets renameDataset(String username, boolean admin, long id, String name) {
        Datasets dataset = dataset(username, admin, id);
        dataset.setName(name);
        datasets.update(dataset);
        return dataset;
    }

    @Override
    public void deleteDataset(String username, boolean admin, long id) {
        datasets.delete(dataset(username, admin, id));
    }

    @Override
    public List<List<Double>> rows(String username, boolean admin, long id, long offset, int limit) {
        Datasets dataset = dataset(username, admin, id);
        return datasets.rows(id, DataManagerServiceBean.columns(dataset).size(), offset, limit);
    }

    private Users user(String username) {
        Users user = users.findByUsername(username);
        if (user == null) {
            throw new NotFoundException("User not found: " + username);
        }
        return user;
    }

    private static boolean mine(Users owner, String username, boolean admin) {
        return admin || owner != null && owner.getUsername().equals(username);
    }
}
