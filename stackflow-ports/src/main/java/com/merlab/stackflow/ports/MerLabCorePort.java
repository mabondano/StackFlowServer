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
package com.merlab.stackflow.ports;

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.ExampleRun;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The only door to MerLabCore (DISENO_REVISION_3 §5, step E1.4). The rest of the server knows this interface, never the
 * classes of the library. It grows with group E.
 */
public interface MerLabCorePort {

    /** Name of this engine in {@code /health/ready} and {@code /info}. */
    String ENGINE = "merlabcore";

    /** Most values that one operation may create, and that one stack may hold: the memory of the server has an end. */
    int MAX_VALUES = 1_000_000;

    /** For callers without a database, such as the examples. */
    Function<StackElement, String> NOWHERE = signal -> {
        throw new CapabilityNotSupportedException("There is no database here to save a signal");
    };

    /** Every operation of the RPN engine, in the order of MerLabCore. */
    List<OperationDescriptor> listRpnOperations();

    /**
     * The algorithms of {@link #catalog} as operations: the full class name is the token, and the arity is 0, because they
     * do not work on a stack.
     */
    List<OperationDescriptor> listAlgorithms();

    /**
     * Runs one operation on a stack: it takes its arguments from the top and puts its result there.
     *
     * @param stack bottom first; not changed
     * @param options what a few operations can do differently (E5.2), such as {@code alignment}; usually empty
     * @param save    stores the signal of the operation {@code save} and returns its reference, such as {@code signal:12}
     * @return the new stack; what the operation did not touch is the same as before
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if there is no such operation or option
     * @throws com.merlab.stackflow.domain.error.ConflictException if it cannot work with what lies on the stack
     */
    List<StackElement> applyRpn(String token, List<StackElement> stack, Map<String, Object> options,
            Function<StackElement, String> save);

    /** Without options and without a place for {@code save}. */
    default List<StackElement> applyRpn(String token, List<StackElement> stack) {
        return applyRpn(token, stack, Map.of(), NOWHERE);
    }

    /**
     * Runs a whole expression with the parser of MerLabCore. A token is an operation, {@code pad} (the next {@code +}
     * fills up the shorter signal with zeros), a variable, a number, {@code true}, {@code false} or a text in quotes.
     *
     * @param tokens    from left to right
     * @param inputs    lie on the stack at the beginning, bottom first
     * @param variables values that the expression calls by name
     * @param save      as in {@link #applyRpn(String, List, Map, Function)}
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if a token is unknown or an operation cannot
     *         work with its arguments; the detail names the token
     */
    RpnResult evaluate(List<String> tokens, List<StackElement> inputs, Map<String, StackElement> variables,
            Function<StackElement, String> save);

    /** Without a place for {@code save}. */
    default RpnResult evaluate(List<String> tokens, List<StackElement> inputs, Map<String, StackElement> variables) {
        return evaluate(tokens, inputs, variables, NOWHERE);
    }

    /** Everything in the catalog of MerLabCore: algorithms, components and demos (E4.1), sorted by id. */
    List<CatalogEntry> catalog();

    /**
     * Runs a demo of the catalog (E4.1), always with its own data. Only one runs at a time; a second caller waits.
     *
     * @param key its id, in any case
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is no such demo
     * @throws com.merlab.stackflow.domain.error.AlgorithmNotExecutableException if it would open a window on the server
     * @throws com.merlab.stackflow.domain.error.UnprocessableResultException if it fails; the message says why
     */
    ExampleRun runExample(String key);

    /**
     * What an algorithm of the catalog asks for (E4.7).
     *
     * @param algorithm its id, the full name of the class
     */
    AlgorithmShape describeAlgorithm(String algorithm);

    /**
     * Checks a run without calculating: names, types and actions.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if something does not fit; the detail says where
     */
    void checkAlgorithm(AlgorithmRun run);

    /**
     * Runs an algorithm with the data of the user. Several can run at the same time.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException like {@link #checkAlgorithm}
     * @throws com.merlab.stackflow.domain.error.UnprocessableResultException if MerLabCore cannot calculate with the
     *         values; the message is its own
     */
    AlgorithmOutcome runAlgorithm(AlgorithmRun run);

    /** As {@link #runAlgorithm}, but the algorithm stays in memory with what it has learned (H2.2, DA-022). */
    default TrainedAlgorithm.Training trainAlgorithm(AlgorithmRun run) {
        throw new CapabilityNotSupportedException("This engine cannot keep a trained algorithm");
    }

    /** Whether MerLabCore works: it calculates something small and checks the result. */
    EngineHealth health();

    /**
     * Reads an HDF5 file with {@code HDF5DataLoader} of MerLabCore (F3.5, DA-014): two tables of doubles become a
     * {@code DATASET} with {@code inputs} and {@code targets}.
     *
     * @param inputs path of the input table inside the file, such as {@code /inputs}
     * @param targets path of the target table inside the file
     */
    default StackElement loadHdf5(java.nio.file.Path file, String inputs, String targets) {
        throw new CapabilityNotSupportedException("This engine cannot read HDF5 files");
    }
}
