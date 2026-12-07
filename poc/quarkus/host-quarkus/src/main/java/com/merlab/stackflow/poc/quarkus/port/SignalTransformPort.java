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
package com.merlab.stackflow.poc.quarkus.port;

import java.util.List;

/**
 * Port to the signal transforms of the engine (PoC, Q0.3). Pure Java: no framework types, so the same port
 * works in WildFly and in Quarkus.
 */
public interface SignalTransformPort {

    /**
     * Discrete Fourier transform of real samples.
     *
     * @param samples real samples; the length must be a power of two
     * @return one {@code [re, im]} pair per frequency bin, in bin order
     * @throws IllegalArgumentException if the length is not a power of two
     */
    List<double[]> fft(List<Double> samples);
}
