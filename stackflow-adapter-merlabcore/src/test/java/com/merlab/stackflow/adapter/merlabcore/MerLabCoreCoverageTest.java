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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.signals.miniserver.AlgorithmCatalog;
import com.merlab.signals.miniserver.AlgorithmDescriptor;
import com.merlab.signals.rpn.RPNEngine;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.operation.OperationSource;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Nothing of MerLabCore is forgotten (E1.7, DA-008): every public class and every demo has its step in
 * {@code docs/v2/MERLABCORE_COBERTURA.md}. If a new MerLabCore brings a class, this test fails until the plan has it.
 */
class MerLabCoreCoverageTest {

    /** Relative to this module, where Maven and NetBeans run the tests. */
    private static final Path PLAN = Path.of("..", "docs", "v2", "MERLABCORE_COBERTURA.md");

    private static final Pattern ROW = Pattern.compile("\\| (E\\d+\\.\\d+) \\| (.*?) \\| (.*?) \\|");
    private static final Pattern NAME = Pattern.compile("`([^`]+)`");

    @Test
    void everyPublicClassHasExactlyOneStep() throws IOException, URISyntaxException {
        List<String> planned = names(2);
        assertEquals(new TreeSet<>(publicClasses()), new TreeSet<>(planned));
        assertEquals(new TreeSet<>(planned).size(), planned.size(), "no class twice");
    }

    @Test
    void everyDemoOfTheCatalogHasAStep() throws IOException {
        Set<String> planned = names(3).stream().filter(name -> !name.endsWith("*"))
                .collect(Collectors.toCollection(TreeSet::new));
        Set<String> demos = AlgorithmCatalog.defaultCatalog().list().stream().filter(AlgorithmDescriptor::executable)
                .map(AlgorithmDescriptor::id).collect(Collectors.toCollection(TreeSet::new));
        assertEquals(demos, planned);
    }

    /**
     * The end of group E (E32.6): every public class is in the catalog (a result record arrives as JSON), every
     * algorithm runs, the 41 operations are offered and every demo of MerLabCore, with the 6 it does not list, is
     * there: on the server or in the IDE.
     */
    @Test
    void everythingCanBeUsed() throws IOException, URISyntaxException {
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter();
        Set<String> classes = merLabCore.catalog().stream().filter(entry -> entry.kind() != CatalogEntry.Kind.EXAMPLE)
                .map(CatalogEntry::id).collect(Collectors.toSet());
        List<String> missing = publicClasses().stream().filter(name -> !classes.contains(name) && !isRecord(name))
                .toList();
        assertTrue(missing.isEmpty(), missing.toString());
        assertTrue(merLabCore.catalog().stream().filter(entry -> entry.kind() == CatalogEntry.Kind.ALGORITHM)
                .allMatch(CatalogEntry::executable), "every algorithm runs on the server");
        assertEquals(41, merLabCore.listRpnOperations().stream()
                .filter(one -> one.source() == OperationSource.MERLABCORE_RPN).count());
        Set<String> demos = merLabCore.catalog().stream().filter(entry -> entry.kind() == CatalogEntry.Kind.EXAMPLE)
                .map(CatalogEntry::id).collect(Collectors.toSet());
        assertTrue(demos.containsAll(AlgorithmCatalog.defaultCatalog().list().stream()
                .filter(AlgorithmDescriptor::executable).map(AlgorithmDescriptor::id).toList()));
        assertEquals(302, demos.size());
    }

    /** The names of one column of the plan. */
    private static List<String> names(int column) throws IOException {
        List<String> names = Files.readAllLines(PLAN).stream().map(ROW::matcher).filter(Matcher::matches)
                .flatMap(row -> NAME.matcher(row.group(column)).results()).map(name -> name.group(1)).toList();
        assertTrue(names.size() > 200, PLAN + " has the table");
        return names;
    }

    /** Public classes of the jar that are not nested and not examples. */
    private static List<String> publicClasses() throws IOException, URISyntaxException {
        Path jarFile = Path.of(RPNEngine.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        try (JarFile jar = new JarFile(jarFile.toFile())) {
            return jar.stream().map(entry -> entry.getName())
                    .filter(name -> name.endsWith(".class") && !name.contains("$") && !name.equals("module-info.class"))
                    .filter(name -> !name.toLowerCase(Locale.ROOT).contains("example"))
                    .map(name -> name.substring(0, name.length() - ".class".length()).replace('/', '.'))
                    .filter(MerLabCoreCoverageTest::isPublic)
                    .toList();
        }
    }

    /** A result such as {@code TrainingResult}: it arrives as a JSON object, it is not created by itself. */
    private static boolean isRecord(String name) {
        try {
            return Class.forName(name, false, MerLabCoreCoverageTest.class.getClassLoader()).isRecord();
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException(name, ex);
        }
    }

    private static boolean isPublic(String name) {
        try {
            return Modifier.isPublic(
                    Class.forName(name, false, MerLabCoreCoverageTest.class.getClassLoader()).getModifiers());
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException(name, ex);
        }
    }
}
