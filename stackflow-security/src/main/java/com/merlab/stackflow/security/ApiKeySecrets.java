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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Secrets of API keys (C3.5), pure Java (R2): {@code sfk_} and 256 random bits as text. SHA-256 without salt is enough
 * here, unlike for passwords: nobody can guess a random secret of this length, and the hash must be found with one
 * query.
 */
public final class ApiKeySecrets {

    /** Start of every secret ("StackFlow key"), so a leaked one is easy to recognise. */
    public static final String START = "sfk_";

    /** Characters kept in clear text to tell keys apart: {@code sfk_3f9a}. */
    public static final int PREFIX_LENGTH = 8;

    private static final int RANDOM_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private ApiKeySecrets() {
    }

    /** A new secret: {@code sfk_} and 43 URL-safe characters. */
    public static String create() {
        byte[] bytes = new byte[RANDOM_BYTES];
        RANDOM.nextBytes(bytes);
        return START + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** The first characters of the secret, stored and shown in lists. */
    public static String prefix(String secret) {
        return secret.substring(0, PREFIX_LENGTH);
    }

    /** SHA-256 of the secret as 64 hex characters. */
    public static String hash(String secret) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("every Java platform has SHA-256", e);
        }
    }
}
