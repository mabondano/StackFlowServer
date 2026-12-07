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
package com.merlab.stackflow.poc.quarkus.adapter;

import com.merlab.signals.core.Complex;
import com.merlab.signals.core.SignalProcessor;
import com.merlab.stackflow.poc.quarkus.port.SignalTransformPort;
import java.util.ArrayList;
import java.util.List;

/**
 * {@link SignalTransformPort} backed by MerLabCore ({@code SignalProcessor.fft}, the same code as the RPN
 * operation {@code fft}). Pure Java: no CDI or EJB annotations; the host creates it.
 */
public final class MerLabCoreSignalTransformAdapter implements SignalTransformPort {

    @Override
    public List<double[]> fft(List<Double> samples) {
        List<Complex> bins = SignalProcessor.fft(samples);
        List<double[]> pairs = new ArrayList<>(bins.size());
        for (Complex bin : bins) {
            pairs.add(new double[] {bin.re, bin.im});
        }
        return pairs;
    }
}
