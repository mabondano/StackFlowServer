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
package com.merlab.stackflow.contract.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /users/me/password}. {@link #toString()} shows neither password.
 *
 * @param currentPassword the password of now
 * @param newPassword     the new one, {@value UserCreateDTO#MIN_PASSWORD_LENGTH} to 200 characters
 */
public record PasswordChangeDTO(
        @NotBlank @Size(max = 200) String currentPassword,
        @NotBlank @Size(min = UserCreateDTO.MIN_PASSWORD_LENGTH, max = 200) String newPassword) {

    @Override
    public String toString() {
        return "PasswordChangeDTO[***]";
    }
}
