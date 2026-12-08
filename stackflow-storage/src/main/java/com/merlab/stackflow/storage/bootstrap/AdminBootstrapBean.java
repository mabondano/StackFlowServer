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

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.logging.Logger;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Initial administrator from {@value AdminBootstrap#PASSWORD_ENV} (C1.7, DISENO_REVISION_3 §14). The host calls
 * {@link #bootstrap} once when the application has started (after Flyway and Hibernate ORM); the rules are in
 * {@link AdminBootstrap}. The password is stored only as a BCrypt hash and never logged.
 */
@ApplicationScoped
public class AdminBootstrapBean {

    private static final Logger LOG = Logger.getLogger(AdminBootstrapBean.class.getName());

    private final AdminAccountDao dao;

    @Inject
    public AdminBootstrapBean(AdminAccountDao dao) {
        this.dao = dao;
    }

    /** Applies the decision of {@link AdminBootstrap} with this password and returns it. */
    @Transactional
    public AdminBootstrap.Action bootstrap(String password) {
        AdminBootstrap.Action action = AdminBootstrap.decide(password,
                dao.anyUserWithRole(AdminBootstrap.ROLE), dao.findUserId(AdminBootstrap.USERNAME));
        switch (action) {
            case SKIP_NO_PASSWORD -> LOG.info(() -> AdminBootstrap.PASSWORD_ENV
                    + " is not set: no initial administrator");
            case SKIP_ADMIN_EXISTS -> LOG.info("An administrator exists: initial administrator not needed");
            case PROMOTE_EXISTING -> {
                long id = dao.findUserId(AdminBootstrap.USERNAME).orElseThrow();
                dao.updatePasswordHash(id, BCrypt.hashpw(password, BCrypt.gensalt()));
                dao.grantRole(id, AdminBootstrap.ROLE);
                LOG.info(() -> "Initial administrator: user '" + AdminBootstrap.USERNAME + "' is now ADMIN");
            }
            case CREATE -> {
                long id = dao.createUser(AdminBootstrap.USERNAME, AdminBootstrap.EMAIL,
                        BCrypt.hashpw(password, BCrypt.gensalt()));
                dao.grantRole(id, AdminBootstrap.ROLE);
                LOG.info(() -> "Initial administrator: user '" + AdminBootstrap.USERNAME + "' created as ADMIN");
            }
        }
        return action;
    }
}
