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

import com.merlab.stackflow.adapter.jakarta.error.ErrorDTOFactory;
import com.merlab.stackflow.adapter.jakarta.error.ErrorDetailPolicy;
import io.quarkus.runtime.LaunchMode;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

/**
 * Chooses how much detail error responses show (DISENO_CLASES_REST §3.8): {@link ErrorDetailPolicy#DEV}
 * in Quarkus dev mode ({@code quarkus:dev}), {@link ErrorDetailPolicy#PROD} otherwise (tests too, so they
 * see what a client sees). The exception mappers of {@code adapter-jakarta} receive the factory.
 */
@ApplicationScoped
public class ErrorHandlingProducer {

    @Produces
    @Singleton
    ErrorDTOFactory errorDTOFactory() {
        boolean dev = LaunchMode.current() == LaunchMode.DEVELOPMENT;
        return new ErrorDTOFactory(dev ? ErrorDetailPolicy.DEV : ErrorDetailPolicy.PROD);
    }
}
