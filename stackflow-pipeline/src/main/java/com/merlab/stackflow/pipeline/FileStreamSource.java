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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.ports.StreamSourcePort;
import com.merlab.stackflow.storage.file.FileStorageService;
import com.merlab.stackflow.storage.importer.CsvImporter;
import com.merlab.stackflow.storage.importer.OhlcvImporter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Plays a CSV file of {@code /files} as if the prices came in now (I4.3, DA-021), so a stream can be tried while the market
 * is closed. At the end of the file the stream stops; a new start begins at the first line.
 */
@ApplicationScoped
public class FileStreamSource implements StreamSourcePort {

    private static final Logger LOG = Logger.getLogger(FileStreamSource.class.getName());

    private static final String FILE_ID = "fileId";
    private static final String VALUES = "values";
    private static final String TIME_COLUMN = "timeColumn";
    private static final String INTERVAL = "intervalMs";
    private static final String SPEED = "speed";
    private static final Set<String> NAMES = Set.of(FILE_ID, VALUES, TIME_COLUMN, INTERVAL, SPEED);

    private static final double STANDARD_INTERVAL = 100;

    private final FileStorageService files;

    @Inject
    public FileStreamSource(FileStorageService files) {
        this.files = files;
    }

    @Override
    public String type() {
        return "FILE";
    }

    @Override
    public void check(String username, Map<String, Object> settings, boolean timed) {
        Plan plan = Plan.of(settings);
        if (timed && plan.timeColumn == null) {
            throw invalid(TIME_COLUMN, "a window in milliseconds needs it");
        }
        StoredFile file;
        try {
            file = files.find(plan.fileId);
        } catch (NotFoundException e) {
            file = null;
        }
        if (file == null || !username.equals(file.owner())) {
            throw invalid(FILE_ID, "you have no file " + plan.fileId);
        }
        try (BufferedReader reader = reader(plan)) {
            plan.columns(reader.readLine());
        } catch (IOException e) {
            throw invalid(FILE_ID, "file " + plan.fileId + " cannot be read");
        }
    }

    private BufferedReader reader(Plan plan) {
        return new BufferedReader(new InputStreamReader(files.open(plan.fileId), StandardCharsets.UTF_8));
    }

    @Override
    public Connection open(String username, Map<String, Object> settings, Receiver receiver) {
        Plan plan = Plan.of(settings);
        CountDownLatch closed = new CountDownLatch(1);
        Thread.ofPlatform().daemon().name("stream-file-" + plan.fileId).start(() -> {
            String error = null;
            try (BufferedReader reader = reader(plan)) {
                play(plan, reader, receiver, closed);
            } catch (InterruptedException e) {
                error = "interrupted";
            } catch (StackflowException e) {
                error = e.getMessage();
            } catch (IOException | RuntimeException e) {
                LOG.log(Level.WARNING, "File " + plan.fileId + " cannot be played", e);
                error = "File " + plan.fileId + " cannot be read";
            }
            if (closed.getCount() > 0) {
                receiver.ended(error);
            }
        });
        return closed::countDown;
    }

    static void play(Plan plan, BufferedReader reader, Receiver receiver, CountDownLatch closed)
            throws IOException, InterruptedException {
        Columns columns = plan.columns(reader.readLine());
        long start = System.nanoTime();
        double offset = 0; // milliseconds from the start to this point
        Long before = null;
        int number = 1;
        for (String line = reader.readLine(); line != null; line = reader.readLine()) {
            number++;
            if (line.isBlank()) {
                continue;
            }
            List<String> cells = CsvImporter.split(line, columns.delimiter);
            if (cells.size() != columns.count) {
                throw new ValidationFailedException("Line " + number + " has " + cells.size() + " values, the header "
                        + columns.count);
            }
            Long time = columns.time < 0 ? null : (long) OhlcvImporter.millis(cells.get(columns.time), number);
            if (plan.speed > 0) {
                offset += before == null ? 0 : Math.max(0, time - before) / plan.speed;
                before = time;
            } else if (number > 2) {
                offset += plan.interval;
            }
            long wait = (long) (offset * 1e6) - (System.nanoTime() - start);
            if (closed.await(Math.max(0, wait), TimeUnit.NANOSECONDS)) {
                return;
            }
            while (receiver.room() == 0) { // the calculation is slower than the file
                if (closed.await(20, TimeUnit.MILLISECONDS)) {
                    return;
                }
            }
            receiver.point(time, numbers(columns, cells, number));
        }
    }

    private static List<Double> numbers(Columns columns, List<String> cells, int line) {
        List<Double> numbers = new ArrayList<>(columns.values.size());
        for (int column : columns.values) {
            String cell = cells.get(column);
            double number;
            try {
                number = Double.parseDouble(cell);
            } catch (NumberFormatException e) {
                number = Double.NaN;
            }
            if (!Double.isFinite(number)) {
                throw new ValidationFailedException("Line " + line + ": '" + cell + "' is no number");
            }
            numbers.add(number);
        }
        return numbers;
    }

    private static ValidationFailedException invalid(String name, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("source." + name, message)));
    }

    /** Where the columns lie. */
    private record Columns(char delimiter, int count, List<Integer> values, int time) {
    }

    /**
     * The settings.
     *
     * @param timeColumn {@code null} without one
     * @param interval   milliseconds between two points
     * @param speed      1 as fast as recorded, 60 an hour in a minute; 0 if {@code interval} counts
     */
    record Plan(long fileId, List<String> values, String timeColumn, double interval, double speed) {

        static Plan of(Map<String, Object> settings) {
            settings.keySet().stream().filter(name -> !NAMES.contains(name)).findFirst().ifPresent(name -> {
                throw invalid(name, "unknown setting");
            });
            long id;
            try {
                id = Long.parseLong(String.valueOf(settings.get(FILE_ID)));
            } catch (NumberFormatException e) {
                throw invalid(FILE_ID, "must be the id of a file, from GET /files");
            }
            if (!(settings.get(VALUES) instanceof Collection<?> names) || names.isEmpty()
                    || !names.stream().allMatch(String.class::isInstance)) {
                throw invalid(VALUES, "must be a list of columns of the file, such as [\"close\"]");
            }
            Object time = settings.get(TIME_COLUMN);
            if (time != null && !(time instanceof String)) {
                throw invalid(TIME_COLUMN, "must be a column of the file");
            }
            if (settings.containsKey(SPEED) && (time == null || settings.containsKey(INTERVAL))) {
                throw invalid(SPEED, "needs " + TIME_COLUMN + ", and no " + INTERVAL);
            }
            return new Plan(id, names.stream().map(String.class::cast).toList(), (String) time,
                    number(settings, INTERVAL, 0, 3_600_000, STANDARD_INTERVAL), number(settings, SPEED, 0.001, 1e9, 0));
        }

        private static double number(Map<String, Object> settings, String name, double least, double most,
                double standard) {
            Object value = settings.get(name);
            if (value == null) {
                return standard;
            }
            if (!(value instanceof Number number) || !(number.doubleValue() >= least && number.doubleValue() <= most)) {
                throw invalid(name, "must be a number from " + least + " to " + most);
            }
            return number.doubleValue();
        }

        private Columns columns(String header) {
            if (header == null) {
                throw invalid(FILE_ID, "the file is empty");
            }
            String line = header.startsWith("﻿") ? header.substring(1) : header;
            char delimiter = line.indexOf(';') >= 0 ? ';' : line.indexOf('\t') >= 0 ? '\t' : ',';
            List<String> names = CsvImporter.split(line, delimiter);
            return new Columns(delimiter, names.size(),
                    values.stream().map(name -> column(names, name, VALUES)).toList(),
                    timeColumn == null ? -1 : column(names, timeColumn, TIME_COLUMN));
        }

        private static int column(List<String> names, String name, String setting) {
            int column = names.indexOf(name);
            if (column < 0) {
                throw invalid(setting, "the file has no column " + name + "; it has " + names);
            }
            return column;
        }
    }
}
