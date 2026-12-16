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
package com.merlab.stackflow.adapter.jakarta.stream;

import com.merlab.stackflow.adapter.jakarta.job.JobMapper;
import com.merlab.stackflow.adapter.jakarta.pipeline.PipelineMapper;
import com.merlab.stackflow.adapter.jakarta.stack.StackMapper;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.pipeline.PipelineRunRequestDTO;
import com.merlab.stackflow.contract.stream.StreamDTO;
import com.merlab.stackflow.contract.stream.StreamEventBatchDTO;
import com.merlab.stackflow.contract.stream.StreamResultDTO;
import com.merlab.stackflow.contract.stream.WindowSpecDTO;
import com.merlab.stackflow.pipeline.SavedStream;
import com.merlab.stackflow.pipeline.StreamContent;
import com.merlab.stackflow.pipeline.StreamPoint;
import com.merlab.stackflow.pipeline.StreamResult;
import com.merlab.stackflow.pipeline.WindowSpec;
import java.util.List;

/** Between the DTOs of {@code /streams} and the classes of the server (I1.4). */
public final class StreamMapper {

    private static final String TUMBLING = "TUMBLING";

    private StreamMapper() {
    }

    /**
     * The configuration goes the same way as in the run of a pipeline, so the same errors come back.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if a value does not fit
     */
    public static StreamContent toContent(StreamDTO body) {
        WindowSpecDTO window = body.window();
        return new StreamContent(body.name(), body.description(), body.sourceType(), window.type(),
                new WindowSpec(WindowSpec.Unit.valueOf(window.unit()), window.size(), window.slideOrSize()),
                body.projectId(), body.pipelineVersion(),
                PipelineMapper.toRequest(1, new PipelineRunRequestDTO(null, null, body.config(), null, null)).config(),
                body.retentionDaysOrDefault(), body.source());
    }

    public static List<StreamPoint> toPoints(StreamEventBatchDTO body) {
        return body.points().stream().map(point -> new StreamPoint(point.timestamp(), point.values())).toList();
    }

    public static StreamDTO toDTO(SavedStream stream) {
        StreamContent content = stream.content();
        WindowSpec window = content.window();
        return new StreamDTO(stream.id(), content.name(), content.description(), content.sourceType(),
                new WindowSpecDTO(content.windowType(), window.unit().name(), window.size(),
                        TUMBLING.equals(content.windowType()) ? null : window.slide()),
                content.projectId(), content.pipelineVersion(), content.config(), content.retentionDays(), stream.state(),
                stream.errorMessage(), stream.droppedPoints(), stream.createdBy(), stream.createdAt().toString(),
                content.source().isEmpty() ? null : content.source());
    }

    public static StreamResultDTO toDTO(StreamResult result) {
        ErrorDTO error = result.errorCode() == null ? null
                : JobMapper.toErrorDTO(result.errorCode(), result.errorMessage(), null);
        return new StreamResultDTO(result.streamId(), result.windowIndex(), result.windowStart(), result.windowEnd(),
                result.pointCount(), result.outputs() == null ? null : StackMapper.toDTOs(result.outputs()),
                result.metrics(), error, result.producedAt().toString());
    }
}
