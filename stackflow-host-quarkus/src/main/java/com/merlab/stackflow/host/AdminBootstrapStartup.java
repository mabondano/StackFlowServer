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
package com.merlab.stackflow.host;

import com.merlab.stackflow.storage.bootstrap.AdminBootstrap;
import com.merlab.stackflow.storage.bootstrap.AdminBootstrapBean;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Starts {@link AdminBootstrapBean} with {@value AdminBootstrap#PASSWORD_ENV} (C1.7). Quarkus fires
 * {@link StartupEvent} once Flyway has migrated and Hibernate ORM is ready; the standard
 * {@code @Initialized(ApplicationScoped.class)} comes too early for the {@code EntityManager}.
 *
 * <p>Off in the {@code %test} profile ({@value #ENABLED} = false): the tests start the application as well and
 * must not store the real password in stackflowdb_test.</p>
 */
@ApplicationScoped
public class AdminBootstrapStartup {

    /** Switch of the bootstrap at start; false in the {@code %test} profile. */
    public static final String ENABLED = "stackflow.admin.bootstrap.enabled";

    private final boolean enabled;

    public AdminBootstrapStartup(@ConfigProperty(name = ENABLED, defaultValue = "true") boolean enabled) {
        this.enabled = enabled;
    }

    void onStart(@Observes StartupEvent event, AdminBootstrapBean bootstrap) {
        if (enabled) {
            bootstrap.bootstrap(System.getenv(AdminBootstrap.PASSWORD_ENV));
        }
    }
}
