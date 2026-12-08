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
package com.merlab.stackflow.storage.bootstrap;

import java.util.Optional;

/**
 * The decision of the initial administrator (C1.7), without database or container: {@link AdminBootstrapBean}
 * reads the state and carries out what {@link #decide} returns (rule R2).
 *
 * <p>Agreed with the user (08.12.2026): only while no user has the role {@code ADMIN}. If the user
 * {@value #USERNAME} exists (v1 has one), it gets the role and the password of {@value #PASSWORD_KEY};
 * otherwise it is created. Once an administrator exists, nothing is touched.</p>
 */
public final class AdminBootstrap {

    /**
     * Configuration key of the password of the initial administrator, in {@code config/stackflow.local.properties}
     * (decided with the user, 08.12.2026, step C3.1). The environment variable {@value #PASSWORD_ENV} still works.
     */
    public static final String PASSWORD_KEY = "stackflow.admin.password";
    /** Environment variable with the same value as {@value #PASSWORD_KEY} (C1.7). */
    public static final String PASSWORD_ENV = "STACKFLOW_ADMIN_PASSWORD";
    /** User name of the initial administrator. */
    public static final String USERNAME = "admin";
    /** E-mail of a newly created administrator ({@code users.email} is mandatory). */
    public static final String EMAIL = "admin@localhost";
    /** Role of the administrator (Annex A.5). */
    public static final String ROLE = "ADMIN";

    /** What the bootstrap does. */
    public enum Action {
        /** {@value #PASSWORD_KEY} is not set (or blank): nothing happens. */
        SKIP_NO_PASSWORD,
        /** A user with the role {@code ADMIN} already exists: nothing happens. */
        SKIP_ADMIN_EXISTS,
        /** The user {@value #USERNAME} exists: it gets the role {@code ADMIN} and the new password. */
        PROMOTE_EXISTING,
        /** The user {@value #USERNAME} is created with the role {@code ADMIN}. */
        CREATE
    }

    private AdminBootstrap() {
    }

    /**
     * @param password      value of {@value #PASSWORD_KEY}, may be {@code null}
     * @param adminExists   whether some user already has the role {@code ADMIN}
     * @param existingAdmin id of the user {@value #USERNAME}, if it exists
     */
    public static Action decide(String password, boolean adminExists, Optional<Long> existingAdmin) {
        if (password == null || password.isBlank()) {
            return Action.SKIP_NO_PASSWORD;
        }
        if (adminExists) {
            return Action.SKIP_ADMIN_EXISTS;
        }
        return existingAdmin.isPresent() ? Action.PROMOTE_EXISTING : Action.CREATE;
    }
}
