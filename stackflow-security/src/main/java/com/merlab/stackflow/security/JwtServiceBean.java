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

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Clock;
import java.time.Duration;
import java.util.Collection;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * {@link JwtService} with the configuration of the server (C3.1). Thin (R2): {@link JwtCodec} does the work.
 *
 * <p>Both values come from {@code config/stackflow.local.properties} (decided with the user, 08.12.2026); an
 * environment variable of the same name ({@code STACKFLOW_JWT_SECRET}) also works. Without a valid secret the
 * server still starts; every call then fails with a message that names the missing key.</p>
 */
@ApplicationScoped
public class JwtServiceBean implements JwtService {

    /** Secret that signs the tokens, at least {@value JwtCodec#MIN_SECRET_LENGTH} characters. Never in git. */
    public static final String SECRET_KEY = "stackflow.jwt.secret";

    /** Lifetime of a token as ISO-8601 duration; {@code application.properties} sets {@code PT8H}. */
    public static final String EXPIRY_KEY = "stackflow.jwt.expiry";

    /** How long after the login a token can still be renewed; {@code application.properties} sets {@code PT24H}. */
    public static final String LONGEST_KEY = "stackflow.jwt.maxSession";

    private final Optional<String> secret;
    private final Duration expiry;
    private final Duration longest;
    private final SessionGate gate;
    private volatile JwtCodec codec;

    @Inject
    public JwtServiceBean(@ConfigProperty(name = SECRET_KEY) Optional<String> secret,
            @ConfigProperty(name = EXPIRY_KEY, defaultValue = "PT8H") Duration expiry,
            @ConfigProperty(name = LONGEST_KEY, defaultValue = "PT24H") Duration longest, SessionGate gate) {
        this.secret = secret;
        this.expiry = expiry;
        this.longest = longest;
        this.gate = gate;
    }

    @Override
    public IssuedToken issue(String username, Collection<String> roles, LoginSession session) {
        return codec().issue(username, roles, session);
    }

    @Override
    public Optional<TokenClaims> verify(String token) {
        return codec().verify(token).filter(gate::isOpen);
    }

    private JwtCodec codec() {
        JwtCodec current = codec;
        if (current == null) {
            try {
                current = new JwtCodec(secret.orElse(null), expiry, longest, Clock.systemUTC());
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException(e.getMessage() + ": set " + SECRET_KEY
                        + " in config/stackflow.local.properties", e);
            }
            codec = current;
        }
        return current;
    }
}
