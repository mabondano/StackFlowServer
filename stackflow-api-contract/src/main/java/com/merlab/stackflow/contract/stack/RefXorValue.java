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
package com.merlab.stackflow.contract.stack;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.util.Collection;

/**
 * Class-level rule of {@link StackElementDTO}: exactly one of {@code ref} and {@code value} is set, and an
 * inline list has at most {@link StackElementDTO#MAX_INLINE_VALUES} entries.
 *
 * <p>Written as a plain Bean Validation constraint (no {@code @AssertTrue} getter), so JSON mappers do not
 * see an extra property. Violations are reported on the {@code value} field.</p>
 */
@Documented
@Constraint(validatedBy = RefXorValue.Validator.class)
@Target(TYPE)
@Retention(RUNTIME)
public @interface RefXorValue {

    String message() default "exactly one of ref and value must be set";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** Checks a {@link StackElementDTO}. */
    class Validator implements ConstraintValidator<RefXorValue, StackElementDTO> {

        @Override
        public boolean isValid(StackElementDTO element, ConstraintValidatorContext context) {
            if (element == null) {
                return true;
            }
            boolean hasRef = element.ref() != null;
            boolean hasValue = element.value() != null;
            if (hasRef == hasValue) {
                return violation(context, "exactly one of ref and value must be set");
            }
            if (element.value() instanceof Collection<?> list && list.size() > StackElementDTO.MAX_INLINE_VALUES) {
                return violation(context, "inline value has more than " + StackElementDTO.MAX_INLINE_VALUES
                        + " entries; use a ref");
            }
            return true;
        }

        private static boolean violation(ConstraintValidatorContext context, String message) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(message).addPropertyNode("value").addConstraintViolation();
            return false;
        }
    }
}
