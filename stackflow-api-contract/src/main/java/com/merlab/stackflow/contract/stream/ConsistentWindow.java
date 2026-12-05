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
package com.merlab.stackflow.contract.stream;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Class-level rules of {@link WindowSpecDTO} that involve more than one field:
 * <ul>
 *   <li>{@code size} at most {@link WindowSpecDTO#MAX_COUNT} for {@code COUNT} and
 *       {@link WindowSpecDTO#MAX_MILLISECONDS} for {@code MILLISECONDS} (reported on {@code size});</li>
 *   <li>{@code SLIDING} needs a {@code slide} no larger than {@code size}; {@code TUMBLING} accepts none, or one
 *       equal to {@code size} (reported on {@code slide}).</li>
 * </ul>
 * Missing or invalid single fields are left to their own constraints.
 */
@Documented
@Constraint(validatedBy = ConsistentWindow.Validator.class)
@Target(TYPE)
@Retention(RUNTIME)
public @interface ConsistentWindow {

    String message() default "inconsistent window";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** Checks a {@link WindowSpecDTO}. */
    class Validator implements ConstraintValidator<ConsistentWindow, WindowSpecDTO> {

        @Override
        public boolean isValid(WindowSpecDTO window, ConstraintValidatorContext context) {
            if (window == null || window.size() == null) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            boolean valid = true;
            long size = window.size();
            if ("COUNT".equals(window.unit()) && size > WindowSpecDTO.MAX_COUNT) {
                valid = report(context, "size", "at most " + WindowSpecDTO.MAX_COUNT + " points");
            } else if ("MILLISECONDS".equals(window.unit()) && size > WindowSpecDTO.MAX_MILLISECONDS) {
                valid = report(context, "size", "at most " + WindowSpecDTO.MAX_MILLISECONDS + " ms (7 days)");
            }
            Long slide = window.slide();
            if ("SLIDING".equals(window.type())) {
                if (slide == null) {
                    valid = report(context, "slide", "a SLIDING window needs a slide");
                } else if (slide > size) {
                    valid = report(context, "slide", "slide must not be larger than size");
                }
            } else if ("TUMBLING".equals(window.type()) && slide != null && slide != size) {
                valid = report(context, "slide", "a TUMBLING window has no slide (or slide = size)");
            }
            return valid;
        }

        private static boolean report(ConstraintValidatorContext context, String field, String message) {
            context.buildConstraintViolationWithTemplate(message).addPropertyNode(field).addConstraintViolation();
            return false;
        }
    }
}
