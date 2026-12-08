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
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Starts {@link AdminBootstrapBean} with {@value AdminBootstrap#PASSWORD_KEY} (C1.7). Quarkus fires
 * {@link StartupEvent} once Flyway has migrated and Hibernate ORM is ready; the standard
 * {@code @Initialized(ApplicationScoped.class)} comes too early for the {@code EntityManager}.
 *
 * <p>The password comes from {@code config/stackflow.local.properties} (since C3.1, decided with the user); the
 * environment variable {@value AdminBootstrap#PASSWORD_ENV} still works, Quarkus maps it to the same key.</p>
 *
 * <p>Off in the {@code %test} profile ({@value #ENABLED} = false): the tests start the application as well and
 * must not store the real password in stackflowdb_test.</p>
 */
@ApplicationScoped
public class AdminBootstrapStartup {

    /** Switch of the bootstrap at start; false in the {@code %test} profile. */
    public static final String ENABLED = "stackflow.admin.bootstrap.enabled";

    private final boolean enabled;
    private final Optional<String> password;

    public AdminBootstrapStartup(@ConfigProperty(name = ENABLED, defaultValue = "true") boolean enabled,
            @ConfigProperty(name = AdminBootstrap.PASSWORD_KEY) Optional<String> password) {
        this.enabled = enabled;
        this.password = password;
    }

    void onStart(@Observes StartupEvent event, AdminBootstrapBean bootstrap) {
        if (enabled) {
            bootstrap.bootstrap(password.orElse(null));
        }
    }
}
