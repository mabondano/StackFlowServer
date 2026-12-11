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

import com.merlab.stackflow.domain.error.AlgorithmNotExecutableException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.CatalogEntry.Kind;
import com.merlab.stackflow.domain.ml.CatalogQuery;
import com.merlab.stackflow.domain.ml.ExampleRun;
import com.merlab.stackflow.ports.MerLabCorePort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.function.Predicate;

/** {@link MLCoreService}. */
@ApplicationScoped
public class MLCoreServiceBean implements MLCoreService {

    private final MerLabCorePort merLabCore;

    @Inject
    public MLCoreServiceBean(MerLabCorePort merLabCore) {
        this.merLabCore = merLabCore;
    }

    @Override
    public List<CatalogEntry> catalog(CatalogQuery query) {
        return find(query, entry -> true);
    }

    @Override
    public List<CatalogEntry> algorithms(CatalogQuery query) {
        return find(query, entry -> entry.kind() == Kind.ALGORITHM);
    }

    @Override
    public List<CatalogEntry> components(CatalogQuery query) {
        return find(query, entry -> entry.kind() == Kind.COMPONENT);
    }

    @Override
    public List<CatalogEntry> examples(CatalogQuery query) {
        return find(query, entry -> entry.kind() == Kind.EXAMPLE && entry.executable());
    }

    @Override
    public CatalogEntry algorithm(String id) {
        return merLabCore.catalog().stream().filter(entry -> entry.kind() != Kind.EXAMPLE && entry.id().equalsIgnoreCase(id))
                .findFirst().orElseThrow(() -> new NotFoundException("Algorithm not found: " + id));
    }

    @Override
    public CatalogEntry example(String key) {
        CatalogEntry example = merLabCore.catalog().stream()
                .filter(entry -> entry.kind() == Kind.EXAMPLE && entry.id().equalsIgnoreCase(key)).findFirst()
                .orElseThrow(() -> new NotFoundException("Example not found: " + key));
        if (!example.executable()) {
            throw new AlgorithmNotExecutableException(
                    example.id() + " opens a window, which nobody would see on a server; run it in the IDE");
        }
        return example;
    }

    @Override
    public ExampleRun runExample(String key) {
        return merLabCore.runExample(example(key).id());
    }

    private List<CatalogEntry> find(CatalogQuery query, Predicate<CatalogEntry> list) {
        return merLabCore.catalog().stream().filter(list).filter(query::matches).toList();
    }
}
