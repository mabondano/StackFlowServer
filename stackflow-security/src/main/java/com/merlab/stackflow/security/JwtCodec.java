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
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jose4j.jwa.AlgorithmConstraints;
import org.jose4j.jws.AlgorithmIdentifiers;
import org.jose4j.jws.JsonWebSignature;
import org.jose4j.jwt.JwtClaims;
import org.jose4j.jwt.MalformedClaimException;
import org.jose4j.jwt.NumericDate;
import org.jose4j.jwt.consumer.InvalidJwtException;
import org.jose4j.jwt.consumer.JwtConsumer;
import org.jose4j.jwt.consumer.JwtConsumerBuilder;
import org.jose4j.keys.HmacKey;
import org.jose4j.lang.JoseException;

/**
 * Issues and checks the login tokens (C3.1, DISENO_REVISION_3 §14): JWT signed with HS256. Pure Java (R2), the logic
 * behind {@link JwtServiceBean}.
 *
 * <p>Claims: {@code iss} = {@value #ISSUER}, {@code sub} = user name, {@code roles}, {@code iat}, {@code exp} and a
 * random {@code jti}; {@code auth_time} and {@code ses} are the {@link LoginSession}. A token is accepted only with algorithm HS256, the right signature, this issuer, a subject and
 * an expiry in the future: so {@code alg: none} or a token signed with another key is rejected.</p>
 */
public final class JwtCodec {

    /** Shortest accepted secret: HS256 needs a key of at least 256 bits. */
    public static final int MIN_SECRET_LENGTH = 32;

    /** Value of the claim {@code iss}. */
    public static final String ISSUER = "stackflow";

    /** Name of the claim with the roles. */
    public static final String ROLES_CLAIM = "roles";

    private static final String LOGIN_CLAIM = "auth_time";
    private static final String SESSION_CLAIM = "ses";

    private final HmacKey key;
    private final Duration expiry;
    private final Duration longest;
    private final Clock clock;

    /**
     * @param secret at least {@value #MIN_SECRET_LENGTH} bytes in UTF-8
     * @param expiry how long a token is valid, positive
     * @param clock  time source (fixed in tests)
     * @throws IllegalArgumentException if the secret is too short or the expiry is not positive
     */
    public JwtCodec(String secret, Duration expiry, Clock clock) {
        this(secret, expiry, expiry, clock);
    }

    /** @param longest how long after the login a token can still be valid, however often it is renewed */
    public JwtCodec(String secret, Duration expiry, Duration longest, Clock clock) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_LENGTH) {
            throw new IllegalArgumentException("The JWT secret needs at least " + MIN_SECRET_LENGTH + " characters");
        }
        if (expiry == null || expiry.isNegative() || expiry.isZero()) {
            throw new IllegalArgumentException("The token lifetime must be positive: " + expiry);
        }
        this.key = new HmacKey(bytes);
        this.expiry = expiry;
        this.longest = longest == null || longest.compareTo(expiry) < 0 ? expiry : longest;
        this.clock = clock;
    }

    /** A new token for this user, valid for the configured lifetime from now. */
    public IssuedToken issue(String username, Collection<String> roles) {
        return issue(username, roles, new LoginSession(clock.instant(), 0));
    }

    /**
     * A token of this login. It ends after the configured lifetime, or earlier at the longest time after the login.
     *
     * @throws IllegalArgumentException if that time is over
     */
    public IssuedToken issue(String username, Collection<String> roles, LoginSession session) {
        Instant now = clock.instant();
        Instant last = session.loginAt().plus(longest);
        if (!last.isAfter(now)) {
            throw new IllegalArgumentException("The login is too old");
        }
        Instant end = now.plus(expiry);
        Instant expiresAt = (end.isAfter(last) ? last : end).truncatedTo(ChronoUnit.SECONDS);
        JwtClaims claims = new JwtClaims();
        claims.setIssuer(ISSUER);
        claims.setSubject(username);
        claims.setStringListClaim(ROLES_CLAIM, List.copyOf(roles));
        claims.setIssuedAt(NumericDate.fromSeconds(now.getEpochSecond()));
        claims.setExpirationTime(NumericDate.fromSeconds(expiresAt.getEpochSecond()));
        claims.setNumericDateClaim(LOGIN_CLAIM, NumericDate.fromSeconds(session.loginAt().getEpochSecond()));
        claims.setClaim(SESSION_CLAIM, session.sessionsFrom());
        claims.setJwtId(UUID.randomUUID().toString());
        JsonWebSignature jws = new JsonWebSignature();
        jws.setPayload(claims.toJson());
        jws.setAlgorithmHeaderValue(AlgorithmIdentifiers.HMAC_SHA256);
        jws.setKey(key);
        try {
            return new IssuedToken(jws.getCompactSerialization(), expiresAt);
        } catch (JoseException e) {
            throw new IllegalStateException("Cannot sign the token", e);
        }
    }

    /** The claims of a valid token; empty if the token is malformed, forged, from another issuer or expired. */
    public Optional<TokenClaims> verify(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        JwtConsumer consumer = new JwtConsumerBuilder()
                .setJwsAlgorithmConstraints(AlgorithmConstraints.ConstraintType.PERMIT,
                        AlgorithmIdentifiers.HMAC_SHA256)
                .setVerificationKey(key)
                .setExpectedIssuer(ISSUER)
                .setRequireSubject()
                .setRequireExpirationTime()
                .setEvaluationTime(NumericDate.fromMilliseconds(clock.millis()))
                .build();
        try {
            JwtClaims claims = consumer.processToClaims(token);
            List<String> roles = claims.hasClaim(ROLES_CLAIM) ? claims.getStringListClaimValue(ROLES_CLAIM) : List.of();
            return Optional.of(new TokenClaims(claims.getSubject(), roles,
                    Instant.ofEpochSecond(claims.getExpirationTime().getValue()), session(claims)));
        } catch (InvalidJwtException | MalformedClaimException e) {
            return Optional.empty();
        }
    }

    /** Of a token from before FS6: its own beginning. */
    private static LoginSession session(JwtClaims claims) throws MalformedClaimException {
        NumericDate login = claims.getNumericDateClaimValue(LOGIN_CLAIM);
        if (login == null) {
            login = claims.getIssuedAt();
        }
        Number from = claims.getClaimValue(SESSION_CLAIM, Number.class);
        return new LoginSession(Instant.ofEpochSecond(login == null ? 0 : login.getValue()),
                from == null ? 0 : from.longValue());
    }
}
