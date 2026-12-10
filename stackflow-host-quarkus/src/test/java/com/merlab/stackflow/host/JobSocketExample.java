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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.job.JobEventDTO;
import com.merlab.stackflow.contract.job.JobEventsDTO;

/**
 * Runnable example of {@code /ws/jobs/{jobId}} (D5.1): starts a job of 10 seconds and prints what the server sends
 * while it runs. NetBeans: right click, Run File; no arguments. The server must be running; the account is the one of
 * the ITs ({@code stackflow.it.*} in {@code config/stackflow.local.properties}).
 */
public final class JobSocketExample extends AbstractStackflowIT {

    private JobSocketExample() {
    }

    public static void main(String[] args) throws Exception {
        connect();
        String body = "{\"type\":\"TEST_ECHO\",\"payload\":{\"text\":\"Hello WebSocket\",\"seconds\":10}}";
        JobDTO job = new ObjectMapper().readValue(
                sendJson("POST", ApiPaths.API_BASE + ApiPaths.Jobs.RESOURCE, body).body(), JobDTO.class);
        System.out.println("Job " + job.jobId() + " created, now listening:");

        JobSocketClient client = JobSocketClient.connect(http, baseUrl + "/ws/jobs/" + job.jobId(),
                "Authorization", "Bearer " + token());
        JobEventsDTO news;
        do {
            news = client.next();
            System.out.println("job is " + news.status());
            for (JobEventDTO event : news.events()) {
                System.out.println("   " + event.sequence() + "  " + event.status()
                        + (event.message() == null ? "" : "  " + event.message()));
            }
        } while (!news.finished());
        System.out.println("The server closed the connection: " + client.closed());
        System.out.println("Result: " + get(ApiPaths.API_BASE + "/jobs/" + job.jobId() + "/result").body());
    }
}
