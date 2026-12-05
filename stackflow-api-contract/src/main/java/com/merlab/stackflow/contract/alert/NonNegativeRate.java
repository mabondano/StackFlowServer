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
package com.merlab.stackflow.contract.alert;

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
 * Class-level rule of {@link AlertRuleDTO}: a {@code RATE} rule compares an absolute change, so its threshold
 * must not be negative (it would fire on every reading). Reported on {@code threshold}.
 */
@Documented
@Constraint(validatedBy = NonNegativeRate.Validator.class)
@Target(TYPE)
@Retention(RUNTIME)
public @interface NonNegativeRate {

    String message() default "a RATE threshold must not be negative";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** Checks an {@link AlertRuleDTO}. */
    class Validator implements ConstraintValidator<NonNegativeRate, AlertRuleDTO> {

        @Override
        public boolean isValid(AlertRuleDTO rule, ConstraintValidatorContext context) {
            if (rule == null || rule.threshold() == null || !"RATE".equals(rule.condition())
                    || rule.threshold() >= 0) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("threshold").addConstraintViolation();
            return false;
        }
    }
}
