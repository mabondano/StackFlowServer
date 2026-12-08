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

import java.time.Instant;

/**
 * A newly issued login token (C3.1). {@link #toString()} shows only its start, so it never ends up whole in a log.
 *
 * @param token     the signed JWT (compact form)
 * @param expiresAt end of validity
 */
public record IssuedToken(String token, Instant expiresAt) {

    @Override
    public String toString() {
        String shown = token == null || token.length() <= 8 ? "***" : token.substring(0, 8) + "...";
        return "IssuedToken[token=" + shown + ", expiresAt=" + expiresAt + "]";
    }
}
