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
package com.merlab.stackflow.adapter.merlabcore.algorithm;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * The servers from which a table may be read (E7.6, DA-013). Without this list, whoever uses the REST could make the server
 * ask any address of its own network.
 */
final class AllowedHosts {

    private final Supplier<String> hosts;

    AllowedHosts(Supplier<String> hosts) {
        this.hosts = hosts;
    }

    void check(String address, String at) {
        URI uri;
        try {
            uri = URI.create(address.strip());
        } catch (IllegalArgumentException e) {
            throw new InputProblem(at, "is not a web address");
        }
        boolean secure = "https".equalsIgnoreCase(uri.getScheme());
        if (uri.getHost() == null || uri.getUserInfo() != null || !secure && !"http".equalsIgnoreCase(uri.getScheme())) {
            throw new InputProblem(at, "must be an address such as https://data.example.org/table.csv");
        }
        String port = ":" + (uri.getPort() >= 0 ? uri.getPort() : secure ? 443 : 80);
        List<String> allowed = Arrays.stream(hosts.get().split(",")).map(String::strip).toList();
        if (allowed.stream().noneMatch(one -> one.equalsIgnoreCase(uri.getHost())
                || one.equalsIgnoreCase(uri.getHost() + port))) {
            throw new InputProblem(at, "must be on one of the servers of stackflow.ml.httpHosts: " + String.join(", ", allowed));
        }
    }
}
