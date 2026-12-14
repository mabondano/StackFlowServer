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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/** F3.5: HDF5 through the port of MerLabCore, and images with javax.imageio. */
class Hdf5ImageImporterTest {

    @Test
    void hdf5GoesThroughMerLabCoreAndTheCopyIsRemoved() throws IOException {
        MerLabCorePort port = Mockito.mock(MerLabCorePort.class);
        List<Path> seen = new ArrayList<>();
        Mockito.when(port.loadHdf5(Mockito.any(), Mockito.eq("/x"), Mockito.eq("/targets"))).thenAnswer(call -> {
            Path file = call.getArgument(0);
            seen.add(file);
            assertEquals("HDF", Files.readString(file));
            return new StackElement(ElementType.DATASET, null, Map.of("inputs", List.of(List.of(1.0, 2.0),
                    List.of(3.0, 4.0)), "targets", List.of(List.of(0.0), List.of(1.0))), Map.of());
        });
        Hdf5Importer importer = new Hdf5Importer(port);
        StackElement dataset = importer.read(new ByteArrayInputStream("HDF".getBytes()), ElementType.DATASET,
                Map.of("inputs", "/x"));
        assertEquals(List.of(List.of(0.0), List.of(1.0)), ((Map<?, ?>) dataset.value()).get("targets"));
        StackElement signal = importer.read(new ByteArrayInputStream("HDF".getBytes()), ElementType.SIGNAL,
                Map.of("inputs", "/x", "column", 1));
        assertEquals(List.of(2.0, 4.0), signal.value());
        assertThrows(ValidationFailedException.class, () -> importer.read(new ByteArrayInputStream("HDF".getBytes()),
                ElementType.SIGNAL, Map.of("inputs", "/x", "column", 2)));
        assertFalse(seen.stream().anyMatch(Files::exists), "the temporary copy is deleted");
    }

    private static byte[] png() throws IOException {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, 0xffffff);
        image.setRGB(1, 0, 0xff0000);
        image.setRGB(0, 1, 0x00ff00);
        image.setRGB(1, 1, 0x000000);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    @Test
    void anImageRowByRow() throws IOException {
        ImageImporter importer = new ImageImporter();
        StackElement gray = importer.read(new ByteArrayInputStream(png()), ElementType.SIGNAL, Map.of());
        List<?> values = (List<?>) gray.value();
        assertEquals(1.0, (Double) values.get(0), 1e-9);
        assertEquals(0.299, (Double) values.get(1), 1e-9);
        assertEquals(0.587, (Double) values.get(2), 1e-9);
        assertEquals(0.0, (Double) values.get(3), 1e-9);
        assertEquals(2, gray.meta().get("width"));
        assertEquals(2, gray.meta().get("height"));
        assertEquals(List.of(1.0, 1.0, 0.0, 0.0),
                importer.read(new ByteArrayInputStream(png()), ElementType.SIGNAL, Map.of("channel", "RED")).value());
        assertThrows(ValidationFailedException.class, () -> importer.read(new ByteArrayInputStream(png()),
                ElementType.SIGNAL, Map.of("channel", "alpha")));
        assertThrows(ValidationFailedException.class, () -> importer.read(new ByteArrayInputStream("x".getBytes()),
                ElementType.SIGNAL, Map.of()));
        assertThrows(ValidationFailedException.class, () -> importer.read(new ByteArrayInputStream(png()),
                ElementType.DATASET, Map.of()));
    }
}
