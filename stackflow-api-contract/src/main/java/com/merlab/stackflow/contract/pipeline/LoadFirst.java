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
package com.merlab.stackflow.contract.pipeline;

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
 * Class-level rule of {@link PipelineDTO}: the first step is a {@code LOAD}, because every other step works on
 * data that is already on the stack. Reported on the {@code steps} field. An empty or missing list is left to
 * {@code @NotEmpty}.
 */
@Documented
@Constraint(validatedBy = LoadFirst.Validator.class)
@Target(TYPE)
@Retention(RUNTIME)
public @interface LoadFirst {

    String message() default "the first step must be a LOAD";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** Checks a {@link PipelineDTO}. */
    class Validator implements ConstraintValidator<LoadFirst, PipelineDTO> {

        @Override
        public boolean isValid(PipelineDTO pipeline, ConstraintValidatorContext context) {
            if (pipeline == null || pipeline.steps() == null || pipeline.steps().isEmpty()) {
                return true;
            }
            PipelineStepDTO first = pipeline.steps().get(0);
            if (first != null && "LOAD".equals(first.kind())) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("steps").addConstraintViolation();
            return false;
        }
    }
}
