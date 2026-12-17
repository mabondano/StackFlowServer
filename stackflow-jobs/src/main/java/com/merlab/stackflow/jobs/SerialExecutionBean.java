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
package com.merlab.stackflow.jobs;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Runs work one after the other in a single thread (D3.3, DISENO_REVISION_3 §7): the lane {@link ExecutionLane#SERIAL}.
 *
 * <p>Work in this lane must not wait for other work in this lane; that would never end.</p>
 */
@ApplicationScoped
public class SerialExecutionBean {

    static final String THREAD_NAME = "stackflow-serial";

    private final ThreadPoolExecutor thread =
            new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), SerialExecutionBean::newThread);

    /** Waits for its turn in another thread; the caller goes on at once. */
    public void execute(Runnable work) {
        thread.execute(work);
    }

    /** How much work waits for its turn. */
    public int waiting() {
        return thread.getQueue().size();
    }

    /** The server stops: what is waiting does not start any more, and running work does not hold up the server. */
    @PreDestroy
    void stop() {
        thread.getQueue().clear();
        thread.shutdown();
    }

    private static Thread newThread(Runnable work) {
        Thread thread = new Thread(work, THREAD_NAME);
        thread.setDaemon(true);
        // libraries must find the classes of the server, whoever sends the first work
        thread.setContextClassLoader(SerialExecutionBean.class.getClassLoader());
        return thread;
    }
}
