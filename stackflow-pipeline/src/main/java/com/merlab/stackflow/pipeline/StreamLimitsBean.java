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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.logging.Logger;

/** The limits of the streams, from the settings. A wrong value counts as the standard, with a warning. */
@ApplicationScoped
public class StreamLimitsBean {

    private static final Logger LOG = Logger.getLogger(StreamLimitsBean.class.getName());

    private final ConfigProvider config;

    @Inject
    public StreamLimitsBean(ConfigProvider config) {
        this.config = config;
    }

    /** How many streams calculate at the same time. */
    public int parallelism() {
        return number(ConfigKeys.STREAM_PARALLELISM, 64);
    }

    /** Most points of one stream that wait. */
    public int bufferPoints() {
        return number(ConfigKeys.STREAM_BUFFER_POINTS, 1_000_000);
    }

    private int number(String key, int largest) {
        String standard = ConfigKeys.defaultValue(key).orElseThrow();
        String text = config.find(key).orElse(standard);
        try {
            int number = Integer.parseInt(text.trim());
            if (number >= 1 && number <= largest) {
                return number;
            }
        } catch (NumberFormatException e) {
            // the same warning as for a number out of range
        }
        LOG.warning(key + "=" + text + " is not a number from 1 to " + largest + "; " + standard + " counts");
        return Integer.parseInt(standard);
    }
}
