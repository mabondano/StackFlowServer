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
package com.merlab.stackflow.storage.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;

/** Table {@code stream_results} (I1.1, V019): what one window of a stream gave. */
@Entity
@Table(name = "stream_results")
@NamedQueries({
    @NamedQuery(name = "StreamResults.findByStream",
            query = "SELECT r FROM StreamResults r WHERE r.streamId = :stream ORDER BY r.windowIndex DESC"),
    @NamedQuery(name = "StreamResults.findAfter", query = "SELECT r FROM StreamResults r "
            + "WHERE r.streamId = :stream AND r.windowIndex > :after ORDER BY r.windowIndex"),
    @NamedQuery(name = "StreamResults.countByStream",
            query = "SELECT COUNT(r) FROM StreamResults r WHERE r.streamId = :stream")})
public class StreamResults implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "stream_id", updatable = false)
    private Long streamId;

    @Column(name = "window_index", updatable = false)
    private long windowIndex;

    /** In the unit of the window. */
    @Column(name = "window_start", updatable = false)
    private long windowStart;

    /** In the unit of the window, exclusive. */
    @Column(name = "window_end", updatable = false)
    private long windowEnd;

    @Column(name = "point_count", updatable = false)
    private int pointCount;

    @Column(name = "outputs_json", length = Integer.MAX_VALUE)
    private String outputsJson;

    @Column(name = "metrics_json", length = Integer.MAX_VALUE)
    private String metricsJson;

    @Column(name = "error_code")
    private String errorCode;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "produced_at", updatable = false)
    private Instant producedAt;

    protected StreamResults() {
    }

    public StreamResults(Long streamId, long windowIndex, long windowStart, long windowEnd, int pointCount, Instant
            producedAt) {
        this.streamId = streamId;
        this.windowIndex = windowIndex;
        this.windowStart = windowStart;
        this.windowEnd = windowEnd;
        this.pointCount = pointCount;
        this.producedAt = producedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getStreamId() {
        return streamId;
    }

    public long getWindowIndex() {
        return windowIndex;
    }

    public long getWindowStart() {
        return windowStart;
    }

    public long getWindowEnd() {
        return windowEnd;
    }

    public int getPointCount() {
        return pointCount;
    }

    public String getOutputsJson() {
        return outputsJson;
    }

    public void setOutputsJson(String outputsJson) {
        this.outputsJson = outputsJson;
    }

    public String getMetricsJson() {
        return metricsJson;
    }

    public void setMetricsJson(String metricsJson) {
        this.metricsJson = metricsJson;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Instant getProducedAt() {
        return producedAt;
    }

    @Override
    public int hashCode() {
        return StreamResults.class.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof StreamResults one && id != null && id.equals(one.getId());
    }

    @Override
    public String toString() {
        return "StreamResults[id=" + id + "]";
    }
}
