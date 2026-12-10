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

import com.merlab.stackflow.storage.entity.ApiKeys;

/**
 * A new API key and its secret (C3.5). The secret exists only here: the database has its hash.
 *
 * @param key    the stored key
 * @param secret the full secret, shown to the user once
 */
public record CreatedApiKey(ApiKeys key, String secret) {

    @Override
    public String toString() {
        return "CreatedApiKey[key=" + key + ", secret=***]";
    }
}
