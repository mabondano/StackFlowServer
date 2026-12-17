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
package com.merlab.stackflow.contract.rag;

import jakarta.validation.constraints.NotBlank;

/**
 * A use case made with the UseCase Factory.
 *
 * @param family for example {@code Document}
 * @param status {@code Available}, {@code Unavailable} or {@code Cleanup Pending}: out of service, its data still there
 * @param mode   {@code Compose}: made of steps; or {@code Fixed Template}
 * @param target where it searches
 */
public record FactoryPublicationDTO(@NotBlank String id, @NotBlank String title, String family, @NotBlank String status,
        String mode, String target) {
}
