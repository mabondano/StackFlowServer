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

import com.merlab.stackflow.security.JwtCodec;
import com.merlab.stackflow.security.JwtServiceBean;
import io.restassured.RestAssured;
import io.restassured.specification.RequestSpecification;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.eclipse.microprofile.config.ConfigProvider;

/**
 * Login for the {@code @QuarkusTest} classes (C3.3): since the {@code AuthFilter} every API call needs a token.
 * {@link #given()} is REST Assured's {@code given()} with a valid ADMIN token of the user {@value #USERNAME},
 * signed with the test secret ({@code %test.stackflow.jwt.secret}). That user does not exist in the database:
 * the filter trusts the signed token. Tests of calls without login use {@code RestAssured.given()}.
 */
final class TestAuth {

    /** Name in the test token. */
    static final String USERNAME = "test-admin";

    private static String token;

    private TestAuth() {
    }

    /** A valid token of {@value #USERNAME} with the role ADMIN. */
    static synchronized String token() {
        if (token == null) {
            token = codec(ConfigProvider.getConfig().getValue(JwtServiceBean.SECRET_KEY, String.class), Duration.ofHours(1))
                    .issue(USERNAME, List.of("ADMIN")).token();
        }
        return token;
    }

    /** A codec with this secret and lifetime, issuing now. */
    static JwtCodec codec(String secret, Duration expiry) {
        return codec(secret, expiry, Clock.systemUTC());
    }

    /** A codec with its own clock, to make tokens the server must refuse (other secret, expired). */
    static JwtCodec codec(String secret, Duration expiry, Clock clock) {
        return new JwtCodec(secret, expiry, clock);
    }

    /** {@code given()} with a token that carries exactly these roles (C3.4). */
    static RequestSpecification givenAs(String... roles) {
        String other = codec(ConfigProvider.getConfig().getValue(JwtServiceBean.SECRET_KEY, String.class),
                Duration.ofHours(1)).issue("test-user", List.of(roles)).token();
        return RestAssured.given().header("Authorization", "Bearer " + other);
    }

    /** {@code given()} with {@code Authorization: Bearer <token>}. */
    static RequestSpecification given() {
        return RestAssured.given().header("Authorization", "Bearer " + token());
    }
}
