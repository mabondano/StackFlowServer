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
package com.merlab.stackflow.adapter.merlabcore;

import com.merlab.stackflow.adapter.merlabcore.algorithm.AlgorithmDatabase;
import com.merlab.stackflow.adapter.merlabcore.algorithm.ServerAccess;
import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.OperationExtensions;
import com.merlab.stackflow.ports.PluginExtensions;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import java.nio.file.Path;

/** Offers the {@link MerLabCoreAdapter} to the rest of the server as a CDI bean (R3): one for the whole server. */
@ApplicationScoped
public class MerLabCoreProducer {

    @Produces
    @ApplicationScoped
    MerLabCorePort merLabCore(ConfigProvider config, PluginExtensions plugins, OperationExtensions functions) {
        return new MerLabCoreAdapter(new ServerAccess(() -> Path.of(config.get(ConfigKeys.ML_FILES_DIR)),
                () -> config.get(ConfigKeys.ML_HTTP_HOSTS), () -> database(config),
                () -> Boolean.parseBoolean(config.get(ConfigKeys.ML_NATIVE_MODELS))),
                OperationExtensions.of(plugins).and(functions));
    }

    private static AlgorithmDatabase database(ConfigProvider config) {
        return config.find(ConfigKeys.ML_DB_URL)
                .map(url -> new AlgorithmDatabase(url, config.find(ConfigKeys.ML_DB_USER).orElse(""),
                        config.find(ConfigKeys.ML_DB_PASSWORD).orElse(""), true))
                .orElseGet(() -> new AlgorithmDatabase(config.get("quarkus.datasource.jdbc.url"),
                        config.get("stackflow.db.user"), config.get("stackflow.db.password"), false));
    }

    @PreDestroy
    void stop() {
        QuietConsole.uninstall();
    }
}
