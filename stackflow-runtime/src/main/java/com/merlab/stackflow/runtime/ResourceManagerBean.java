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
package com.merlab.stackflow.runtime;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.ports.MemoryBudget;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The limit of memory for loading stored data whole (F2.3): {@code stackflow.data.maxLoadBytes} for one load and for
 * all loads at the same time. A larger signal or dataset is read page by page instead.
 */
@ApplicationScoped
public class ResourceManagerBean implements MemoryBudget {

    private final ConfigProvider config;
    private final AtomicLong inUse = new AtomicLong();

    @Inject
    public ResourceManagerBean(ConfigProvider config) {
        this.config = config;
    }

    @Override
    public Reservation reserve(long bytes, String what) {
        long max = Long.parseLong(config.get(ConfigKeys.DATA_MAX_LOAD_BYTES).strip());
        if (bytes > max) {
            throw new UnprocessableResultException(what + " is too large to load whole: " + bytes + " bytes, at most "
                    + max + " (" + ConfigKeys.DATA_MAX_LOAD_BYTES + "); read it page by page", null);
        }
        long now = inUse.addAndGet(bytes);
        if (now > max) {
            inUse.addAndGet(-bytes);
            throw new UnprocessableResultException("The server is loading too much data now to load " + what
                    + "; try again in a moment", null);
        }
        AtomicBoolean open = new AtomicBoolean(true);
        return () -> {
            if (open.getAndSet(false)) {
                inUse.addAndGet(-bytes);
            }
        };
    }

    /** Bytes reserved now, for the monitor and the tests. */
    public long inUse() {
        return inUse.get();
    }
}
