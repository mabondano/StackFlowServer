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
package com.merlab.stackflow.adapter.merlabcore;

import com.merlab.signals.core.Complex;
import com.merlab.signals.core.Signal;
import com.merlab.signals.data.DataSet;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the elements of a stack into the objects of MerLabCore and back (E2.1), for one calculation. It remembers where
 * each object came from: what an operation leaves untouched comes back exactly as it was, with its {@code meta}, which
 * MerLabCore does not know.
 *
 * <table>
 * <caption>Who is who</caption>
 * <tr><td>{@code SCALAR}</td><td>{@link Double}</td></tr>
 * <tr><td>{@code SIGNAL}, {@code VECTOR}</td><td>{@link Signal}; a result is always a {@code SIGNAL}</td></tr>
 * <tr><td>{@code COMPLEX_VECTOR}</td><td>{@code List<Complex>}, the result of {@code fft}</td></tr>
 * <tr><td>{@code DATASET}</td><td>{@link DataSet}</td></tr>
 * <tr><td>{@code TEXT}</td><td>{@link String}</td></tr>
 * </table>
 */
final class StackElementCodec {

    private final Map<Object, StackElement> origins = new IdentityHashMap<>();

    /** @throws IllegalArgumentException if the element is a reference or an image: neither has an object in MerLabCore */
    Object decode(StackElement element) {
        if (element.isReference()) {
            throw new IllegalArgumentException(element.ref() + " has not been loaded");
        }
        Object object = switch (element.type()) {
            case SCALAR, TEXT -> element.value();
            case SIGNAL, VECTOR -> new Signal(numbers(element.value()));
            case COMPLEX_VECTOR -> table(element.value()).stream().map(pair -> new Complex(pair.get(0), pair.get(1))).toList();
            case DATASET -> {
                Map<?, ?> rows = (Map<?, ?>) element.value();
                yield new DataSet(signals(rows.get("inputs")), signals(rows.get("targets")));
            }
            case IMAGE, MODEL_REF -> throw new IllegalArgumentException(element.type() + " is no value of MerLabCore");
        };
        origins.put(object, element);
        return object;
    }

    /** @throws IllegalArgumentException if it is an object no element can hold */
    StackElement encode(Object object) {
        StackElement origin = origins.get(object);
        if (origin != null) {
            return origin;
        }
        if (object instanceof Number number) {
            return StackElement.scalar(number.doubleValue());
        }
        if (object instanceof Signal signal) {
            return StackElement.signal(signal.getValues());
        }
        if (object instanceof String || object instanceof Boolean) {
            return StackElement.text(object.toString());
        }
        if (object instanceof double[] values) {
            return StackElement.vector(Arrays.stream(values).boxed().toList());
        }
        if (object instanceof DataSet data) {
            return new StackElement(ElementType.DATASET, null,
                    Map.of("inputs", values(data.getInputs()), "targets", values(data.getTargets())), null);
        }
        if (object instanceof List<?> list && list.stream().allMatch(Complex.class::isInstance)) {
            return new StackElement(ElementType.COMPLEX_VECTOR, null,
                    list.stream().map(Complex.class::cast).map(c -> List.of(c.re, c.im)).toList(), null);
        }
        if (object instanceof List<?> list) {
            return new StackElement(ElementType.VECTOR, null, list, null);
        }
        throw new IllegalArgumentException("no stack element for " + (object == null ? "null" : object.getClass().getName()));
    }

    /** From now on this object is this element, for example with a title. */
    void remember(Object object, StackElement element) {
        origins.put(object, element);
    }

    @SuppressWarnings("unchecked") // StackElement has checked the form
    private static List<Double> numbers(Object value) {
        return (List<Double>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<List<Double>> table(Object value) {
        return (List<List<Double>>) value;
    }

    private static List<Signal> signals(Object rows) {
        return table(rows).stream().map(Signal::new).toList();
    }

    private static List<List<Double>> values(List<Signal> rows) {
        return rows.stream().map(Signal::getValues).toList();
    }
}
