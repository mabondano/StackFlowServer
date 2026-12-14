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
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

/**
 * An image (F3.5, DA-014) as a signal, with {@code javax.imageio} of the JDK, because MerLabCore has no image reader:
 * PNG, JPEG, BMP or GIF; the values from 0 to 1, row by row from the top left; {@code width} and {@code height} in
 * meta. Option {@code channel}: {@code gray} (default), {@code red}, {@code green} or {@code blue}.
 */
public class ImageImporter implements FileImporter {

    static final String CHANNEL = "channel";
    private static final List<String> CHANNELS = List.of("gray", "red", "green", "blue");

    @Override
    public boolean supports(ImportFormat format) {
        return format == ImportFormat.IMAGE;
    }

    @Override
    public Set<String> options() {
        return Set.of(CHANNEL);
    }

    @Override
    public StackElement read(InputStream content, ElementType target, Map<String, Object> options)
            throws IOException {
        if (target != ElementType.SIGNAL) {
            throw new ValidationFailedException("An image becomes a signal, not a " + target);
        }
        String channel = ImportOptions.text(options, CHANNEL, "gray").toLowerCase(Locale.ROOT);
        if (!CHANNELS.contains(channel)) {
            throw ImportOptions.invalid("options." + CHANNEL, "must be one of " + CHANNELS);
        }
        BufferedImage image = ImageIO.read(content);
        if (image == null) {
            throw new ValidationFailedException("The file is not a PNG, JPEG, BMP or GIF image");
        }
        int width = image.getWidth();
        int height = image.getHeight();
        List<Double> values = new ArrayList<>(width * height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                int red = rgb >> 16 & 0xff;
                int green = rgb >> 8 & 0xff;
                int blue = rgb & 0xff;
                double value = switch (channel) {
                    case "red" -> red;
                    case "green" -> green;
                    case "blue" -> blue;
                    default -> 0.299 * red + 0.587 * green + 0.114 * blue; // the luma of ITU-R BT.601
                };
                values.add(value / 255);
            }
        }
        return new StackElement(ElementType.SIGNAL, null, values, Map.of("width", width, "height", height,
                CHANNEL, channel));
    }
}
