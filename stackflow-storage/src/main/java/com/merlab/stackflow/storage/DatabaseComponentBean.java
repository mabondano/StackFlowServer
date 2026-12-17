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
package com.merlab.stackflow.storage;

import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.monitor.Component;
import com.merlab.stackflow.domain.monitor.Component.Kind;
import com.merlab.stackflow.domain.monitor.ComponentSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.Map;
import javax.sql.DataSource;

/** The database of the server (K2.1). */
@ApplicationScoped
public class DatabaseComponentBean implements ComponentSource {

    private static final String NAME = "database";

    private final DataSource database;

    @Inject
    public DatabaseComponentBean(DataSource database) {
        this.database = database;
    }

    @Override
    public Component component() {
        try (Connection connection = database.getConnection()) {
            DatabaseMetaData about = connection.getMetaData();
            return new Component(NAME, Kind.DATABASE, HealthState.UP, about.getDatabaseProductVersion(), null,
                    Map.of("product", about.getDatabaseProductName(), "schema", connection.getCatalog()));
        } catch (SQLException e) {
            // the message of the driver may name the user
            return new Component(NAME, Kind.DATABASE, HealthState.DOWN, null, "The database does not answer", null);
        }
    }
}
