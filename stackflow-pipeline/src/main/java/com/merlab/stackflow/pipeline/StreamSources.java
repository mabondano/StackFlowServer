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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.ports.StreamSourcePort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** The sources that feed a stream by themselves (I4.1); for all others somebody sends the points. */
@ApplicationScoped
public class StreamSources {

    /** Here somebody sends the points. */
    private static final Set<String> SENT = Set.of("REST", "WEBSOCKET", "MESSAGING");

    private final Map<String, StreamSourcePort> sources = new TreeMap<>();

    @Inject
    public StreamSources(@Any Instance<StreamSourcePort> sources) {
        this((Iterable<StreamSourcePort>) sources);
    }

    StreamSources(Iterable<StreamSourcePort> sources) {
        sources.forEach(source -> this.sources.put(source.type(), source));
    }

    /** {@code null} if somebody sends the points. */
    StreamSourcePort find(String type) {
        return sources.get(type);
    }

    /**
     * @param username whose stream it is
     * @throws ValidationFailedException (400) if a setting is wrong, or this server has no such source
     */
    void check(String username, StreamContent content) {
        String type = content.sourceType();
        StreamSourcePort source = sources.get(type);
        if (source != null) {
            source.check(username, content.source(), content.window().unit() == WindowSpec.Unit.MILLISECONDS);
        } else if (!SENT.contains(type)) {
            throw invalid("sourceType", "this server has no source " + type + "; it has " + sources.keySet());
        } else if (!content.source().isEmpty()) {
            throw invalid("source", "must be empty for " + type + "; somebody sends the points");
        }
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
