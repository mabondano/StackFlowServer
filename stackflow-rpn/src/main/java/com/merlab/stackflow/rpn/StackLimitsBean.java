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
package com.merlab.stackflow.rpn;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.DateTimeException;
import java.time.Duration;
import java.util.logging.Logger;

/**
 * Limits of the stack sessions (E2.4), read for every call from the settings {@code stackflow.stack.*}. A wrong value
 * does not stop the sessions: the log names it, and the default counts.
 */
@ApplicationScoped
public class StackLimitsBean {

    private static final Logger LOG = Logger.getLogger(StackLimitsBean.class.getName());

    private static final Duration LONGEST = Duration.ofDays(7);

    private final ConfigProvider config;

    @Inject
    public StackLimitsBean(ConfigProvider config) {
        this.config = config;
    }

    /** How long a session without use stays. */
    public Duration sessionTtl() {
        String text = text(ConfigKeys.STACK_SESSION_TTL);
        try {
            Duration ttl = Duration.parse(text.trim());
            if (ttl.compareTo(Duration.ofSeconds(1)) >= 0 && ttl.compareTo(LONGEST) <= 0) {
                return ttl;
            }
        } catch (DateTimeException e) {
            // the same warning as for a duration out of range
        }
        String standard = standard(ConfigKeys.STACK_SESSION_TTL);
        LOG.warning(ConfigKeys.STACK_SESSION_TTL + "=" + text + " is not a duration from PT1S to P7D; " + standard + " counts");
        return Duration.parse(standard);
    }

    /** Most sessions of one user. */
    public int sessionsPerUser() {
        return number(ConfigKeys.STACK_SESSIONS_PER_USER, 100);
    }

    /** Most elements on the stack of a new session. */
    public int maxDepth() {
        return number(ConfigKeys.STACK_MAX_DEPTH, 10_000);
    }

    private int number(String key, int largest) {
        String text = text(key);
        try {
            int number = Integer.parseInt(text.trim());
            if (number >= 1 && number <= largest) {
                return number;
            }
        } catch (NumberFormatException e) {
            // the same warning as for a number out of range
        }
        LOG.warning(key + "=" + text + " is not a number from 1 to " + largest + "; " + standard(key) + " counts");
        return Integer.parseInt(standard(key));
    }

    private String text(String key) {
        return config.find(key).orElseGet(() -> standard(key));
    }

    private static String standard(String key) {
        return ConfigKeys.defaultValue(key).orElseThrow();
    }
}
