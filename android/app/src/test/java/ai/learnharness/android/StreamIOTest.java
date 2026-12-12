package ai.learnharness.android;

import static org.junit.Assert.*;
import java.io.*;
import java.util.Arrays;
import java.util.zip.*;
import org.junit.Test;

public class StreamIOTest {
    @Test public void acceptsShortReadsExactLimitAndEmptyInput() throws Exception {
        byte[] data = new byte[32769];
        Arrays.fill(data, (byte) 0xf1);
        InputStream shortReads = new ByteArrayInputStream(data) {
            @Override public int read(byte[] b, int off, int len) {
                return super.read(b, off, Math.min(3, len));
            }
        };
        assertArrayEquals(data, StreamIO.readLimited(shortReads, data.length));
        assertArrayEquals(new byte[0], StreamIO.readLimited(shortReads, 0));
        assertArrayEquals(new byte[]{42}, StreamIO.readLimited(new ByteArrayInputStream(new byte[]{42}), 1024));
    }

    @Test public void oversizedInputOnlyConsumesOneExtraByte() {
        ByteArrayInputStream input = new ByteArrayInputStream(new byte[9]);
        assertThrows(IOException.class, () -> StreamIO.readLimited(input, 4));
        assertEquals(4, input.available());
        assertThrows(IOException.class, () -> StreamIO.readLimited(input, 0));
        assertThrows(IllegalArgumentException.class, () -> StreamIO.readLimited(input, -1));
    }

    @Test public void copyStopsAtEachZipEntryAndReusesBuffer() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (int n : new int[]{3, 0, 70_000}) {
                zip.putNextEntry(new ZipEntry("part" + n));
                zip.write(new byte[n]);
                zip.closeEntry();
            }
        }
        byte[] buffer = new byte[257];
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            for (int n : new int[]{3, 0, 70_000}) {
                assertEquals("part" + n, zip.getNextEntry().getName());
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                StreamIO.copy(zip, out, buffer);
                assertEquals(n, out.size());
            }
            assertNull(zip.getNextEntry());
        }
    }

    @Test public void failedWritesPropagateToCaller() {
        OutputStream broken = new OutputStream() {
            @Override public void write(int b) throws IOException { throw new IOException("full"); }
        };
        assertThrows(IOException.class, () -> StreamIO.copy(new ByteArrayInputStream(new byte[]{1}), broken, new byte[1]));
    }
}
