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
package com.merlab.stackflow.contract.support;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Bean Validation helpers for DTO tests (Hibernate Validator, as in WildFly). */
public final class ValidationTestSupport {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

    private ValidationTestSupport() {
    }

    /** All constraint violations of {@code value}. */
    public static <T> Set<ConstraintViolation<T>> violations(T value) {
        return VALIDATOR.validate(value);
    }

    /** The property paths that violate a constraint, sorted (e.g. {@code [count, name]}). */
    public static Set<String> violatedFields(Object value) {
        return violations(value).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /** Fails with the list of violations if {@code value} is not valid. */
    public static void assertValid(Object value) {
        Set<ConstraintViolation<Object>> found = violations(value);
        if (!found.isEmpty()) {
            String details = found.stream()
                    .map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining(", "));
            throw new AssertionError("expected a valid " + value.getClass().getSimpleName() + " but: " + details);
        }
    }
}
