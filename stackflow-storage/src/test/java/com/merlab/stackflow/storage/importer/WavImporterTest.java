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
package com.merlab.stackflow.storage.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.Test;

/** F3.1: a WAV file of the JDK becomes a signal, one channel at a time. */
class WavImporterTest {

    private final WavImporter importer = new WavImporter();

    /** A WAV file with these frames: 16 bit signed, little endian, or 8 bit unsigned. */
    private static byte[] wav(int bits, int channels, int[][] frames) throws IOException {
        int bytes = bits / 8;
        byte[] data = new byte[frames.length * channels * bytes];
        int at = 0;
        for (int[] frame : frames) {
            for (int value : frame) {
                if (bits == 8) {
                    data[at++] = (byte) (value + 128);
                } else {
                    data[at++] = (byte) value;
                    data[at++] = (byte) (value >> 8);
                }
            }
        }
        AudioFormat format = new AudioFormat(8000, bits, channels, bits != 8, false);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(data), format, frames.length),
                AudioFileFormat.Type.WAVE, out);
        return out.toByteArray();
    }

    private StackElement read(byte[] file, Map<String, Object> options) throws IOException {
        return importer.read(new ByteArrayInputStream(file), ElementType.SIGNAL, options);
    }

    @Test
    void aMonoFileBecomesValuesFromMinusOneToOne() throws IOException {
        StackElement signal = read(wav(16, 1, new int[][] {{0}, {16384}, {-32768}, {32767}}), Map.of());
        assertEquals(ElementType.SIGNAL, signal.type());
        assertEquals(List.of(0.0, 0.5, -1.0, 32767 / 32768.0), signal.value());
        assertEquals(8000.0, signal.meta().get("sampleRate"));
        assertEquals(1, signal.meta().get("channels"));
        assertEquals(16, signal.meta().get("bitsPerSample"));
    }

    @Test
    void oneChannelOfAStereoFile() throws IOException {
        byte[] stereo = wav(16, 2, new int[][] {{100, -16384}, {200, 16384}});
        assertEquals(List.of(-0.5, 0.5), read(stereo, Map.of("channel", 1)).value());
        assertEquals(2, read(stereo, Map.of()).meta().get("channels"));
        ValidationFailedException ex = assertThrows(ValidationFailedException.class,
                () -> read(stereo, Map.of("channel", 2)));
        assertEquals("options.channel", ex.details().get(0).field());
    }

    @Test
    void eightBitsAreUnsigned() throws IOException {
        assertEquals(List.of(0.0, -1.0, 0.5), read(wav(8, 1, new int[][] {{0}, {-128}, {64}}), Map.of()).value());
    }

    @Test
    void otherBytesAndOtherTargetsAreRefused() {
        ValidationFailedException ex = assertThrows(ValidationFailedException.class,
                () -> read("not a wav file at all".getBytes(), Map.of()));
        assertTrue(ex.getMessage().startsWith("The file is not a WAV file"), ex.getMessage());
        assertThrows(ValidationFailedException.class, () -> importer.read(new ByteArrayInputStream(new byte[0]),
                ElementType.DATASET, Map.of()));
        assertThrows(ValidationFailedException.class,
                () -> ImportOptions.check(importer, Map.of("delimiter", ";")));
        ImportOptions.check(importer, Map.of("name", "voice", "channel", 0));
    }
}
