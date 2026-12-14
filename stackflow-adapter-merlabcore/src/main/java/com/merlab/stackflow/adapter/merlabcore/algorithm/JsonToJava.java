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

import com.merlab.signals.core.Signal;
import com.merlab.signals.core.SignalStack;
import com.merlab.signals.data.DataLoader;
import com.merlab.signals.data.DataLoaderConfig;
import com.merlab.signals.data.DataSet;
import com.merlab.signals.llm.loader.LLMModelLoader;
import com.merlab.signals.llm.loader.LlamaCppLoader;
import com.merlab.signals.llm.manager.LLMManager;
import com.merlab.signals.llm.model.FoundationModelProcessor;
import com.merlab.signals.ml.DeepEquilibriumProcessor;
import com.merlab.signals.ml.MixtureOfExpertsProcessor;
import com.merlab.signals.ml.PhysicsResidualProcessor;
import com.merlab.signals.nn.processor.ActivationFunctions;
import com.merlab.signals.nn.processor.Layer;
import com.merlab.signals.nn.trainer.ModelTrainer;
import com.merlab.signals.persistence.DatabaseManager;
import com.merlab.signals.persistence.SignalDatabaseLoader;
import com.merlab.signals.reporter.ModelInfo;
import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.ports.MerLabCorePort;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.function.UnaryOperator;

/** Turns the values of a request into the arguments that a method of MerLabCore expects (DISENO_ALGORITMOS §4). */
final class JsonToJava {

    /** Field of an object that names its class; a Java parameter can never have this name. */
    static final String CLASS = "class";

    /** A language model learns from this text, or from a file of the folder (E16.7). */
    static final String MEMORY = "memory:";

    /** A foundation model inside the params is loaded when it is created (E30.2). */
    static final String LOAD = "load";

    /** Texts of MerLabCore that are the name of a file. */
    private static final Set<String> FILES = Set.of("filePath", "modelSource", "csvPath", "jsonPath", "hdf5Path");

    /** The values of a {@code ModelInfo}; only its name is needed. */
    static final List<String> MODEL_INFO = List.of("modelName", "layers", "epochs", "learningRate", "accuracy", "mse", "r2",
            "centroids", "maxIterations");

    private static final int MOST_NEURONS = 1000;

    /** Texts of MerLabCore that are a web address. */
    private static final Set<String> ADDRESSES = Set.of("url", "httpUrl");

    /** Texts of MerLabCore that are the name of a table in the database. */
    private static final Set<String> TABLES = Set.of("table", "tableName");

    /** A class that asks for a password gets the whole connection from the server. */
    private static final String PASSWORD = "password";
    private static final Set<String> CONNECTION = Set.of("url", "jdbcUrl", "user", PASSWORD);

    /** How many values a signal gets, or how many points a table. */
    private static final Set<String> SIZES = Set.of("size", "length", "n", "syntheticN");

    private final Library library;
    private final ParameterNames names;
    private final FileFolder files;
    private final AllowedHosts hosts;
    private final Supplier<AlgorithmDatabase> database;
    private final RpnFormulas formulas;
    private final BooleanSupplier nativeModels;

    JsonToJava(Library library, ParameterNames names, FileFolder files, AllowedHosts hosts,
            Supplier<AlgorithmDatabase> database, BooleanSupplier nativeModels, RpnFormulas formulas) {
        this.nativeModels = nativeModels;
        this.library = library;
        this.names = names;
        this.files = files;
        this.hosts = hosts;
        this.database = database;
        this.formulas = formulas;
    }

    /** A constructor or method with its arguments. */
    record Call<E extends Executable>(E target, Object[] arguments) {
    }

    /**
     * Finds the one whose parameters have the names of the values.
     *
     * @param fixed how many parameters at the beginning are not given by the user; they stay {@code null}
     */
    <E extends Executable> Call<E> choose(List<E> candidates, Map<String, Object> values, int fixed, String at) {
        return choose(null, candidates, values, fixed, at);
    }

    /** @param owner the class that has or inherits them; {@code null} if it does not matter */
    <E extends Executable> Call<E> choose(Class<?> owner, List<E> candidates, Map<String, Object> values, int fixed,
            String at) {
        InputProblem last = null;
        for (E candidate : candidates) {
            if (fits(candidate, values, fixed)) {
                try {
                    return new Call<>(candidate, arguments(owner, candidate, values, fixed, at));
                } catch (InputProblem problem) {
                    last = problem; // another one with the same names may take it
                }
            }
        }
        if (last != null) {
            throw last;
        }
        throw new InputProblem(at, "needs " + String.join(" or ", new LinkedHashSet<>(candidates.stream()
                .map(candidate -> given(candidate, fixed).toString()).toList())) + ", got " + values.keySet());
    }

    /** In {@code trainWithErrors}, which a trainer may inherit from {@code ModelTrainer<P>}, the model that it trains. */
    static Type typeOf(Class<?> owner, Executable call, int i) {
        Type type = call.getGenericParameterTypes()[i];
        if (owner == null || call.getDeclaringClass() != ModelTrainer.class || !(type instanceof TypeVariable<?>)) {
            return type;
        }
        return Arrays.stream(owner.getMethods()).filter(method -> method.getName().equals(Trainers.TRAIN)
                && !method.isBridge() && method.getParameterCount() == 4)
                .<Type>map(method -> method.getParameterTypes()[0]).findFirst().orElse(type);
    }

    /** The names that the user must give. */
    List<String> given(Executable call, int fixed) {
        List<String> all = names.of(call);
        List<String> given = new ArrayList<>();
        for (int i = fixed; i < all.size(); i++) {
            if (!ownedByServer(call, all, i)) {
                given.add(all.get(i));
            }
        }
        return given;
    }

    /** The database; no request gives its address (DA-013). */
    static boolean ownedByServer(Executable call, List<String> names, int i) {
        return call.getParameterTypes()[i] == DatabaseManager.class
                || names.contains(PASSWORD) && CONNECTION.contains(names.get(i));
    }

    private Object owned(String name, Class<?> type) {
        AlgorithmDatabase place = database.get();
        return type == DatabaseManager.class ? new ServerDatabase(place.url(), place.user(), place.password())
                : switch (name) {
                    case "user" -> place.user();
                    case PASSWORD -> place.password();
                    default -> place.url();
                };
    }

    /** The names are the same; the last one may be missing if it is a Java {@code ...}. */
    private boolean fits(Executable call, Map<String, Object> values, int fixed) {
        Set<String> expected = new TreeSet<>(given(call, fixed));
        Set<String> got = new TreeSet<>(values.keySet());
        if (call.isVarArgs()) {
            got.add(names.of(call).get(call.getParameterCount() - 1));
        }
        return expected.equals(got);
    }

    private Object[] arguments(Class<?> owner, Executable call, Map<String, Object> values, int fixed, String at) {
        List<String> all = names.of(call);
        Object[] arguments = new Object[all.size()];
        for (int i = fixed; i < arguments.length; i++) {
            String name = all.get(i);
            Object value = values.get(name);
            boolean left = call.isVarArgs() && i == arguments.length - 1 && value == null;
            Class<?> type = call.getParameterTypes()[i];
            if (ownedByServer(call, all, i)) {
                arguments[i] = owned(name, type);
                continue;
            }
            if (modelSource(call) && value instanceof String text) {
                arguments[i] = source(text, at + "." + name);
                continue;
            }
            arguments[i] = parameter(name, left ? List.of() : value, typeOf(owner, call, i),
                    call instanceof Constructor<?>, at + "." + name); // SignalGenerator needs a file only for FROM_FILE
            if (arguments[i] instanceof LlamaCppLoader) {
                checkNativeModels(at + "." + name);
            }
        }
        if (call.getDeclaringClass() == LlamaCppLoader.class) {
            checkNativeModels(at);
        }
        if (call.getDeclaringClass() == SignalDatabaseLoader.class && !database.get().own()) {
            throw new InputProblem(at, "are not possible: SignalDatabaseLoader reads the table signals of MerLabCore, and "
                    + "this server has no database with it (stackflow.ml.db.url)");
        }
        if (values.containsKey("table")) {
            for (Object columns : arguments) {
                if (columns instanceof List<?> list) {
                    list.forEach(column -> AlgorithmDatabase.checkColumn(column.toString(), at));
                }
            }
        }
        if (call instanceof Constructor<?> && Layer.class.isAssignableFrom(call.getDeclaringClass())
                && values.get("size") instanceof Number size && size.doubleValue() > MOST_NEURONS) {
            throw new InputProblem(at + ".size", "must be at most " + MOST_NEURONS); // it creates a table of size x size
        }
        if (call.getName().equals("interpolate") && arguments.length == 2 && arguments[0] instanceof List<?> few
                && arguments[1] instanceof Integer factor && (long) few.size() * factor > MerLabCorePort.MAX_VALUES) {
            throw new InputProblem(at + ".factor", "would give more than " + MerLabCorePort.MAX_VALUES + " values");
        }
        return arguments;
    }

    /** A language model of llama.cpp runs only where the configuration allows it (E16.8, DA-013). */
    private void checkNativeModels(String at) {
        if (!nativeModels.getAsBoolean()) {
            throw new InputProblem(at, "is switched off: LlamaCppLoader runs a language model inside this server, and "
                    + ConfigKeys.ML_NATIVE_MODELS + " is false");
        }
    }

    /** Where a language model reads its text: MerLabCore would read any file (E16.7, DA-013). */
    private static boolean modelSource(Executable call) {
        return Set.of("loadModel", "initModel").contains(call.getName()) && (LLMModelLoader.class.isAssignableFrom(call.getDeclaringClass())
                || call.getDeclaringClass() == LLMManager.class)
                || call.getName().equals(LOAD) && call.getDeclaringClass() == FoundationModelProcessor.class;
    }

    /** The text of a language model: in the request after memory:, or a file of the folder. */
    private String source(String text, String at) {
        return text.startsWith(MEMORY) ? text : files.resolve(text, at).toString();
    }

    /** One value by its name: some of them have a limit. */
    private Object parameter(String name, Object value, Type type, boolean mayBeEmpty, String at) {
        if (type == int.class && SIZES.contains(name) && value instanceof Number size
                && size.doubleValue() > MerLabCorePort.MAX_VALUES) {
            throw new InputProblem(at, "must be at most " + MerLabCorePort.MAX_VALUES);
        }
        if (type == String.class && value instanceof String text) {
            if (FILES.contains(name) && !(text.isBlank() && mayBeEmpty)) {
                return files.resolve(text, at).toString();
            }
            if (ADDRESSES.contains(name)) {
                hosts.check(text, at);
            }
            if (TABLES.contains(name)) {
                database.get().checkTable(text, at);
            }
        }
        return convert(value, type, at);
    }

    Object convert(Object value, Type type, String at) {
        Class<?> raw = raw(type);
        if (value == null) {
            throw new InputProblem(at, "must not be null");
        }
        if (raw == int.class || raw == Integer.class) {
            return (int) whole(value, Integer.MIN_VALUE, Integer.MAX_VALUE, at);
        }
        if (raw == long.class || raw == Long.class) {
            return whole(value, Long.MIN_VALUE, Long.MAX_VALUE, at);
        }
        if (raw == double.class || raw == Double.class) {
            return number(value, at);
        }
        if (raw == boolean.class || raw == Boolean.class) {
            return is(value, Boolean.class, "true or false", at);
        }
        if (raw == String.class) {
            return is(value, String.class, "a text", at);
        }
        if (raw == Object.class) {
            return any(value, at);
        }
        if (raw == Random.class) {
            return new Random(whole(value, Long.MIN_VALUE, Long.MAX_VALUE, at));
        }
        if (raw == Path.class) {
            return files.resolve(is(value, String.class, "the name of a file", at), at);
        }
        if (raw == DoubleUnaryOperator.class) {
            return function(is(value, String.class, "the name of a function", at), at);
        }
        if (raw == ToDoubleFunction.class && argument(type, 0) == double[].class) {
            Formula formula = new Formula(formulas, is(value, String.class, "a formula in RPN", at), at);
            return (ToDoubleFunction<double[]>) formula::number;
        }
        if (raw == UnaryOperator.class && argument(type, 0) == double[].class) {
            Formula formula = new Formula(formulas, is(value, String.class, "a formula in RPN", at), at);
            return (UnaryOperator<double[]>) formula::list;
        }
        if (raw == MixtureOfExpertsProcessor.Expert.class) { // E17.12: an expert is a formula that gives a list
            Formula formula = new Formula(formulas, is(value, String.class, "a formula in RPN", at), at);
            return (MixtureOfExpertsProcessor.Expert) formula::list;
        }
        if (raw == PhysicsResidualProcessor.Dynamics.class) { // E26.8: x0 is the time, x1 the state
            Formula formula = new Formula(formulas, is(value, String.class, "a formula in RPN", at), at);
            return (PhysicsResidualProcessor.Dynamics) (time, state) -> formula.number(new double[] {time, state});
        }
        if (raw == PhysicsResidualProcessor.ParametricSolution.class) { // E26.8: x0 is the time, x1, x2, ... the parameters
            Formula formula = new Formula(formulas, is(value, String.class, "a formula in RPN", at), at);
            return (PhysicsResidualProcessor.ParametricSolution) (time, parameters) -> {
                double[] x = new double[parameters.length + 1];
                x[0] = time;
                System.arraycopy(parameters, 0, x, 1, parameters.length);
                return formula.number(x);
            };
        }
        if (raw == DeepEquilibriumProcessor.EquilibriumFunction.class) { // E31.13: x0, x1, ... the state, then the input
            Formula formula = new Formula(formulas, is(value, String.class, "a formula in RPN", at), at);
            return (DeepEquilibriumProcessor.EquilibriumFunction) (state, input) -> {
                double[] x = Arrays.copyOf(state, state.length + input.length);
                System.arraycopy(input, 0, x, state.length, input.length);
                return formula.list(x);
            };
        }
        if (raw == Function.class && argument(type, 0) == Signal.class && argument(type, 1) == Signal.class) { // E26.9
            Formula formula = new Formula(formulas, is(value, String.class, "a formula in RPN", at), at);
            return (Function<Signal, Signal>) input -> new Signal(Arrays.stream(formula.list(
                    input.getValues().stream().mapToDouble(Double::doubleValue).toArray())).boxed().toList());
        }
        if (raw.isEnum()) {
            return constant(Arrays.stream(raw.getEnumConstants()).<Enum<?>>map(one -> (Enum<?>) one).toList(), value, at);
        }
        if (raw == Signal.class) {
            List<Double> numbers = new ArrayList<>();
            list(value, at).forEach(one -> numbers.add(number(one, at + "[" + numbers.size() + "]")));
            return new Signal(numbers);
        }
        if (raw == SignalStack.class) {
            SignalStack stack = new SignalStack();
            int i = 0;
            for (Object one : list(value, at)) {
                stack.push((Signal) convert(one, Signal.class, at + "[" + i++ + "]"));
            }
            return stack;
        }
        if (raw.isArray()) {
            return array(list(value, at), type, raw, at);
        }
        if (raw == List.class || raw == Collection.class || raw == Set.class) {
            Collection<Object> items = raw == Set.class ? new LinkedHashSet<>() : new ArrayList<>();
            int i = 0;
            for (Object one : list(value, at)) {
                items.add(convert(one, argument(type, 0), at + "[" + i++ + "]"));
            }
            return items;
        }
        if (raw == Map.class) {
            return map(value, type, at);
        }
        return object(value, raw, at);
    }

    private Object array(List<?> values, Type type, Class<?> raw, String at) {
        Type item = type instanceof GenericArrayType generic ? generic.getGenericComponentType() : raw.getComponentType();
        Object array = Array.newInstance(raw.getComponentType(), values.size());
        for (int i = 0; i < values.size(); i++) {
            Array.set(array, i, convert(values.get(i), item, at + "[" + i + "]"));
        }
        return array;
    }

    private Map<Object, Object> map(Object value, Type type, String at) {
        Map<Object, Object> result = new LinkedHashMap<>();
        is(value, Map.class, "an object", at).forEach((key, one) -> {
            Object name = key;
            if (raw(argument(type, 0)) == Integer.class) {
                try {
                    name = Integer.valueOf(key.toString());
                } catch (NumberFormatException e) {
                    throw new InputProblem(at + "." + key, "its name must be a whole number");
                }
            }
            result.put(name, convert(one, argument(type, 1), at + "." + key));
        });
        return result;
    }

    /** It has no constructor, only a {@code Builder}. */
    private ModelInfo modelInfo(Map<String, Object> fields, String at) {
        for (String name : fields.keySet()) {
            if (!MODEL_INFO.contains(name)) {
                throw new InputProblem(at + "." + name, "is not known; possible: " + MODEL_INFO);
            }
        }
        ModelInfo.Builder info = new ModelInfo.Builder(
                is(fields.get("modelName"), String.class, "a text", at + ".modelName"));
        fields.forEach((name, value) -> {
            String place = at + "." + name;
            switch (name) {
                case "layers" -> {
                    for (Object one : list(value, place)) {
                        ModelInfo.LayerInfo layer = (ModelInfo.LayerInfo) convert(one, ModelInfo.LayerInfo.class, place);
                        info.addLayer(layer.inputs, layer.outputs, layer.activation);
                    }
                }
                case "centroids" -> Arrays.stream((double[][]) convert(value, double[][].class, place))
                        .forEach(info::addClusterCentroid);
                case "epochs" -> info.epochs((int) convert(value, int.class, place));
                case "maxIterations" -> info.maxIterations((int) convert(value, int.class, place));
                case "learningRate" -> info.learningRate(number(value, place));
                case "accuracy" -> info.accuracy(number(value, place));
                case "mse" -> info.mse(number(value, place));
                case "r2" -> info.r2(number(value, place));
                default -> { } // modelName
            }
        });
        return info.build();
    }

    /** Another class of MerLabCore: the fields are the values of its constructor. */
    private Object object(Object value, Class<?> wanted, String at) {
        if (value instanceof String name && !library.constants(wanted).isEmpty()) {
            return constant(library.constants(wanted), name, at);
        }
        if (!wanted.getName().startsWith("com.merlab.")) {
            throw new InputProblem(at, "needs a formula, which is not possible yet");
        }
        Map<String, Object> fields = new LinkedHashMap<>();
        is(value, Map.class, "an object", at).forEach((name, one) -> fields.put(name.toString(), one));
        if (wanted == ModelInfo.class) {
            return modelInfo(fields, at);
        }
        Object name = fields.remove(CLASS);
        if (name == null) {
            if (Modifier.isAbstract(wanted.getModifiers())) {
                throw new InputProblem(at, options(wanted));
            }
            return make(wanted, fields, at);
        }
        Library.Named named = library.find(is(name, String.class, "the name of a class", at + "." + CLASS), wanted,
                at + "." + CLASS);
        if (named.method() != null) {
            List<Method> makers = makers(named.type(), named.method(), wanted);
            if (makers.isEmpty()) {
                throw new InputProblem(at + "." + CLASS, name + " does not create a " + Library.shortName(wanted));
            }
            return create(choose(makers, fields, 0, at), at);
        }
        if (wanted == DataSet.class && DataLoader.class.isAssignableFrom(named.type())) { // a table from a file, for example
            return Calls.invoke(AlgorithmEngine.methods(named.type(), "load", true).get(0), make(named.type(), fields, at),
                    new Object[0], at);
        }
        if (!wanted.isAssignableFrom(named.type()) || Modifier.isAbstract(named.type().getModifiers())) {
            throw new InputProblem(at + "." + CLASS, options(wanted));
        }
        return make(named.type(), fields, at);
    }

    private Object make(Class<?> type, Map<String, Object> fields, String at) {
        if (type == FoundationModelProcessor.class && fields.containsKey(LOAD)) {
            Object text = fields.remove(LOAD);
            Object made = make(type, fields, at);
            Calls.invoke(AlgorithmEngine.methods(type, LOAD, true).get(0), made,
                    new Object[] {source(is(text, String.class, "a text", at + "." + LOAD), at + "." + LOAD)}, at);
            return made;
        }
        Map<String, Method> setters = setters(type);
        Object made = create(choose(Arrays.asList(type.getConstructors()), setters.isEmpty() ? fields : Map.of(), 0, at), at);
        if (!setters.isEmpty()) {
            fields.forEach((name, value) -> {
                Method setter = setters.get(name);
                if (setter == null) {
                    throw new InputProblem(at + "." + name, "is not known; possible: " + setters.keySet());
                }
                Object given = parameter(name, value, setter.getGenericParameterTypes()[0], true, at + "." + name);
                Calls.invoke(setter, made, new Object[] {given}, at);
            });
            if (made instanceof DataLoaderConfig config && fields.containsKey("table")) {
                connect(config, at);
            }
        }
        return made;
    }

    /** The columns are one text here, separated by commas. */
    private void connect(DataLoaderConfig config, String at) {
        for (String columns : Arrays.asList(config.getInputCols(), config.getTargetCols())) {
            if (columns == null) {
                throw new InputProblem(at, "needs inputCols and targetCols");
            }
            for (String column : columns.split(",", -1)) {
                AlgorithmDatabase.checkColumn(column, at);
            }
        }
        AlgorithmDatabase place = database.get();
        config.setJdbcUrl(place.url());
        config.setUser(place.user());
        config.setPassword(place.password());
    }

    /** The fields of a class that is created empty and then filled, such as {@code DataLoaderConfig}; none for the others. */
    static Map<String, Method> setters(Class<?> type) {
        Map<String, Method> setters = new TreeMap<>();
        if (type.getConstructors().length == 1 && type.getConstructors()[0].getParameterCount() == 0) {
            for (Method method : type.getMethods()) {
                String name = method.getName();
                if (name.matches("set[A-Z].*") && method.getParameterCount() == 1) {
                    setters.put(Character.toLowerCase(name.charAt(3)) + name.substring(4), method);
                }
            }
            if (setters.containsKey(PASSWORD)) {
                setters.keySet().removeAll(CONNECTION);
            }
        }
        return setters;
    }

    private static Object create(Call<?> call, String at) {
        return Calls.invoke(call.target(), null, call.arguments(), at);
    }

    /** Static methods of this name that create a {@code wanted}. */
    static List<Method> makers(Class<?> type, String name, Class<?> wanted) {
        return Arrays.stream(type.getMethods()).filter(method -> method.getName().equals(name)
                && Modifier.isStatic(method.getModifiers()) && wanted.isAssignableFrom(method.getReturnType())).toList();
    }

    private String options(Class<?> wanted) {
        List<String> options = library.options(wanted);
        return options.isEmpty() ? "needs a formula, which is not possible yet"
                : "needs \"" + CLASS + "\" with one of " + options;
    }

    /** Parameters of any type, such as the ones of a distance: a number, a list or a table of numbers. */
    private Object any(Object value, String at) {
        if (value instanceof List<?> list) {
            return list.stream().allMatch(List.class::isInstance) && !list.isEmpty() ? convert(value, double[][].class, at)
                    : convert(value, double[].class, at);
        }
        return value instanceof String || value instanceof Boolean ? value : number(value, at);
    }

    static List<String> functions() {
        List<String> functions = new ArrayList<>(List.of("sin", "cos"));
        Arrays.stream(ActivationFunctions.values()).forEach(one -> functions.add(one.name().toLowerCase()));
        return functions;
    }

    private static DoubleUnaryOperator function(String name, String at) {
        return switch (name) {
            case "sin" -> Math::sin;
            case "cos" -> Math::cos;
            default -> Arrays.stream(ActivationFunctions.values()).filter(one -> one.name().equalsIgnoreCase(name))
                    .findFirst().<DoubleUnaryOperator>map(one -> one::apply)
                    .orElseThrow(() -> new InputProblem(at, "must be one of " + functions()));
        };
    }

    private static Enum<?> constant(List<Enum<?>> constants, Object value, String at) {
        return constants.stream().filter(one -> one.name().equalsIgnoreCase(value.toString())).findFirst()
                .orElseThrow(() -> new InputProblem(at, "must be one of " + constants.stream().map(Enum::name).toList()));
    }

    private static <T> T is(Object value, Class<T> type, String expected, String at) {
        if (!type.isInstance(value)) {
            throw new InputProblem(at, "must be " + expected);
        }
        return type.cast(value);
    }

    private static List<?> list(Object value, String at) {
        return is(value, List.class, "a list", at);
    }

    private static double number(Object value, String at) {
        // JSON has no such numbers; Jackson writes them as text, so what the server gives it also takes
        if ("NaN".equals(value) || "Infinity".equals(value) || "-Infinity".equals(value)) {
            return Double.parseDouble((String) value);
        }
        return is(value, Number.class, "a number", at).doubleValue();
    }

    private static long whole(Object value, long min, long max, String at) {
        try {
            long whole = new BigDecimal(is(value, Number.class, "a whole number", at).toString()).longValueExact();
            if (whole >= min && whole <= max) {
                return whole;
            }
        } catch (ArithmeticException | NumberFormatException e) {
            // said below
        }
        throw new InputProblem(at, "must be a whole number from " + min + " to " + max);
    }

    static Class<?> raw(Type type) {
        if (type instanceof Class<?> plain) {
            return plain;
        }
        if (type instanceof ParameterizedType generic) {
            return (Class<?>) generic.getRawType();
        }
        if (type instanceof WildcardType wildcard) {
            return raw(wildcard.getUpperBounds()[0]);
        }
        return type instanceof GenericArrayType array
                ? Array.newInstance(raw(array.getGenericComponentType()), 0).getClass() : Object.class;
    }

    static Type argument(Type type, int index) {
        return type instanceof ParameterizedType generic ? generic.getActualTypeArguments()[index] : Object.class;
    }
}
