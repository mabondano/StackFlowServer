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
package com.merlab.stackflow.security;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.dao.UserSettingDao;
import com.merlab.stackflow.storage.entity.UserSettings;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** {@link UserSettingService} (C4.1). */
@ApplicationScoped
@Transactional
public class UserSettingServiceBean implements UserSettingService {

    /** Size of the column {@code value} (TEXT) in bytes. */
    static final int MAX_VALUE_BYTES = 65_535;

    private static final String DEFAULT_TYPE = "STRING";

    private final UserSettingDao settings;
    private final UserDao users;

    @Inject
    public UserSettingServiceBean(UserSettingDao settings, UserDao users) {
        this.settings = settings;
        this.users = users;
    }

    @Override
    public List<UserSettings> list(String username) {
        return settings.findByUser(user(username).getId());
    }

    @Override
    public List<UserSettings> save(String username, List<UserSettings> changes) {
        Users user = user(username);
        for (UserSettings change : changes) {
            checkSize(change);
        }
        Map<String, UserSettings> byKey = new HashMap<>();
        settings.findByUser(user.getId()).forEach(setting -> byKey.putIfAbsent(setting.getKey(), setting));
        for (UserSettings change : changes) {
            UserSettings setting = byKey.computeIfAbsent(change.getKey(),
                    key -> new UserSettings(user, key, null, null));
            setting.setValue(change.getValue());
            setting.setType(change.getType() == null ? DEFAULT_TYPE : change.getType());
            settings.save(setting);
        }
        return settings.findByUser(user.getId());
    }

    private Users user(String username) {
        Users user = username == null ? null : users.findByUsername(username);
        if (user == null) {
            throw new UnauthorizedException(AuthServiceBean.TOKEN_INVALID);
        }
        return user;
    }

    private static void checkSize(UserSettings change) {
        if (change.getValue() != null
                && change.getValue().getBytes(StandardCharsets.UTF_8).length > MAX_VALUE_BYTES) {
            throw new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("value",
                    "of " + change.getKey() + " is longer than " + MAX_VALUE_BYTES + " bytes")));
        }
    }
}
