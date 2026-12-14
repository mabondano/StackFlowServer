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

import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * A WAV file as a signal (F3.1), with {@code javax.sound.sampled} of the JDK: one channel ({@code channel}, default 0)
 * as values between -1 and 1; {@code sampleRate}, {@code channels} and {@code channel} go to meta. PCM with 8, 16, 24
 * or 32 bits, and 32-bit float.
 */
public class WavImporter implements FileImporter {

    static final String CHANNEL = "channel";

    @Override
    public boolean supports(ImportFormat format) {
        return format == ImportFormat.WAV;
    }

    @Override
    public Set<String> options() {
        return Set.of(CHANNEL);
    }

    @Override
    public StackElement read(InputStream content, ElementType target, Map<String, Object> options)
            throws IOException {
        if (target != ElementType.SIGNAL) {
            throw new ValidationFailedException("A WAV file becomes a signal, not a " + target);
        }
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(content))) {
            AudioFormat format = audio.getFormat();
            int channels = format.getChannels();
            int channel = ImportOptions.index(options, CHANNEL, 0);
            if (channel >= channels) {
                throw ImportOptions.invalid("options." + CHANNEL, "the file has " + channels + " channel(s), "
                        + "from 0 to " + (channels - 1));
            }
            int bytes = format.getSampleSizeInBits() / 8;
            boolean floating = format.getEncoding() == AudioFormat.Encoding.PCM_FLOAT;
            boolean signed = format.getEncoding() == AudioFormat.Encoding.PCM_SIGNED;
            if (!floating && !signed && format.getEncoding() != AudioFormat.Encoding.PCM_UNSIGNED
                    || bytes < 1 || bytes > 4 || floating && bytes != 4) {
                throw new ValidationFailedException("This WAV file is " + format.getEncoding() + " with "
                        + format.getSampleSizeInBits() + " bits; only PCM with 8, 16, 24 or 32 bits and 32-bit "
                        + "float can be imported");
            }
            List<Double> values = new ArrayList<>();
            int size = format.getFrameSize();
            byte[] frames = new byte[size * 4096];
            for (int read = audio.readNBytes(frames, 0, frames.length); read >= size;
                    read = audio.readNBytes(frames, 0, frames.length)) {
                for (int at = 0; at + size <= read; at += size) {
                    values.add(sample(frames, at + channel * bytes, bytes, signed, floating, format.isBigEndian()));
                }
            }
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("sampleRate", (double) format.getSampleRate());
            meta.put("channels", channels);
            meta.put(CHANNEL, channel);
            meta.put("bitsPerSample", format.getSampleSizeInBits());
            return new StackElement(ElementType.SIGNAL, null, values, meta);
        } catch (UnsupportedAudioFileException ex) {
            throw new ValidationFailedException("The file is not a WAV file that Java can read: " + ex.getMessage());
        }
    }

    /** One sample as a value from -1 to 1. */
    private static double sample(byte[] frame, int at, int bytes, boolean signed, boolean floating, boolean bigEndian) {
        long bits = 0;
        for (int i = 0; i < bytes; i++) {
            int b = frame[at + (bigEndian ? i : bytes - 1 - i)] & 0xff;
            bits = bits << 8 | b;
        }
        if (floating) {
            return Float.intBitsToFloat((int) bits);
        }
        double full = Math.pow(2, 8 * bytes - 1);
        if (!signed) {
            return (bits - full) / full;
        }
        long value = bits << (64 - 8 * bytes) >> (64 - 8 * bytes); // the sign of the highest bit
        return value / full;
    }
}
