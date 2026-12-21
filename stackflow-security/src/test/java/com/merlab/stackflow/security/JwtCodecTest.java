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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** {@link JwtCodec} (C3.1): HS256 tokens, and every way a token must be rejected. */
class JwtCodecTest {

    private static final String SECRET = "a-test-secret-for-the-jwt-codec-0123456789";
    private static final Instant NOW = Instant.parse("2026-12-08T09:00:00Z");
    private static final Duration EIGHT_HOURS = Duration.ofHours(8);

    private static JwtCodec codec(String secret, Instant now) {
        return new JwtCodec(secret, EIGHT_HOURS, Clock.fixed(now, ZoneOffset.UTC));
    }

    private static String base64(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String part) {
        return new String(Base64.getUrlDecoder().decode(part), StandardCharsets.UTF_8);
    }

    @Test
    void anIssuedTokenIsValidForEightHours() {
        IssuedToken issued = codec(SECRET, NOW).issue("grace", List.of("ANALYST", "AUDITOR"));
        assertEquals(Instant.parse("2026-12-08T17:00:00Z"), issued.expiresAt());
        Optional<TokenClaims> claims = codec(SECRET, NOW.plus(Duration.ofHours(7))).verify(issued.token());
        assertEquals(Optional.of(new TokenClaims("grace", List.of("ANALYST", "AUDITOR"), issued.expiresAt(),
                new LoginSession(NOW, 0))),
                claims);
    }

    /** FS6: a renewed token still ends 24 hours after the login. */
    @Test
    void aRenewedTokenKeepsItsLogin() {
        LoginSession login = new LoginSession(NOW, 1_700_000_000_123L);
        Instant later = NOW.plus(Duration.ofHours(20));
        IssuedToken renewed = longCodec(later).issue("grace", List.of("ANALYST"), login);
        assertEquals(NOW.plus(Duration.ofHours(24)), renewed.expiresAt());
        assertEquals(login, longCodec(later).verify(renewed.token()).orElseThrow().session());
        assertEquals(NOW.plus(Duration.ofHours(9)),
                longCodec(NOW.plus(Duration.ofHours(1))).issue("grace", List.of(), login).expiresAt());
        assertThrows(IllegalArgumentException.class,
                () -> longCodec(NOW.plus(Duration.ofHours(24))).issue("grace", List.of(), login));
    }

    private static JwtCodec longCodec(Instant now) {
        return new JwtCodec(SECRET, EIGHT_HOURS, Duration.ofHours(24), Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void theTokenIsASignedHs256JwtWithIssuerAndRoles() {
        String[] parts = codec(SECRET, NOW).issue("grace", List.of("ANALYST")).token().split("\\.");
        assertEquals(3, parts.length);
        assertTrue(decode(parts[0]).contains("\"alg\":\"HS256\""), decode(parts[0]));
        String payload = decode(parts[1]);
        assertTrue(payload.contains("\"iss\":\"stackflow\""), payload);
        assertTrue(payload.contains("\"sub\":\"grace\""), payload);
        assertTrue(payload.contains("\"roles\":[\"ANALYST\"]"), payload);
        assertFalse(payload.contains("password"), payload);
    }

    @Test
    void anExpiredTokenIsRejected() {
        String token = codec(SECRET, NOW).issue("grace", List.of("ANALYST")).token();
        assertTrue(codec(SECRET, NOW.plus(EIGHT_HOURS).plusSeconds(1)).verify(token).isEmpty());
    }

    @Test
    void aTokenOfAnotherKeyIsRejected() {
        String token = codec("another-secret-of-another-server-0123456789", NOW).issue("grace", List.of("ADMIN"))
                .token();
        assertTrue(codec(SECRET, NOW).verify(token).isEmpty());
    }

    @Test
    void aChangedPayloadIsRejected() {
        String[] parts = codec(SECRET, NOW).issue("grace", List.of("VIEWER")).token().split("\\.");
        String forged = base64(decode(parts[1]).replace("VIEWER", "ADMIN"));
        assertTrue(codec(SECRET, NOW).verify(parts[0] + "." + forged + "." + parts[2]).isEmpty());
    }

    @Test
    void anUnsignedTokenIsRejected() {
        String payload = base64("{\"iss\":\"stackflow\",\"sub\":\"grace\",\"roles\":[\"ADMIN\"],\"exp\":"
                + NOW.plus(EIGHT_HOURS).getEpochSecond() + "}");
        String none = base64("{\"alg\":\"none\"}") + "." + payload + ".";
        assertTrue(codec(SECRET, NOW).verify(none).isEmpty());
    }

    @Test
    void garbageIsRejected() {
        JwtCodec codec = codec(SECRET, NOW);
        assertTrue(codec.verify(null).isEmpty());
        assertTrue(codec.verify("").isEmpty());
        assertTrue(codec.verify("not.a.token").isEmpty());
    }

    @Test
    void aShortSecretOrNoLifetimeIsAnError() {
        assertThrows(IllegalArgumentException.class, () -> codec("too-short", NOW));
        assertThrows(IllegalArgumentException.class, () -> codec(null, NOW));
        assertThrows(IllegalArgumentException.class,
                () -> new JwtCodec(SECRET, Duration.ZERO, Clock.systemUTC()));
    }

    @Test
    void toStringShowsOnlyTheStartOfTheToken() {
        IssuedToken issued = codec(SECRET, NOW).issue("grace", List.of("ANALYST"));
        assertFalse(issued.toString().contains(issued.token()));
    }
}
