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

import java.time.Instant;

/**
 * What a token keeps of the login (FS6), also when it is renewed.
 *
 * @param loginAt      when the user last wrote the password
 * @param sessionsFrom {@code Users.getSessionsFrom()} at that moment; a change of the password makes it too old
 */
public record LoginSession(Instant loginAt, long sessionsFrom) {
}
