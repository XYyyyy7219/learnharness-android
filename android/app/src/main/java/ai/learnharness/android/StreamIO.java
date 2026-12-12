package ai.learnharness.android;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Android 12 stream operations. Callers retain ownership of both streams. */
final class StreamIO {
    private static final int BUFFER_SIZE = 16 * 1024;

    private StreamIO() {}

    static byte[] readLimited(InputStream input, int limit) throws IOException {
        if (limit < 0) throw new IllegalArgumentException("Negative byte limit");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(Math.min(limit, BUFFER_SIZE));
        byte[] buffer = new byte[BUFFER_SIZE];
        int remaining = limit;
        while (remaining > 0) {
            int n = input.read(buffer, 0, Math.min(remaining, buffer.length));
            if (n == -1) return bytes.toByteArray();
            bytes.write(buffer, 0, n);
            remaining -= n;
        }
        if (input.read() != -1) throw new IOException("Input exceeds " + limit + " bytes");
        return bytes.toByteArray();
    }

    static void copy(InputStream input, OutputStream output, byte[] buffer) throws IOException {
        if (buffer.length == 0) throw new IllegalArgumentException("Empty copy buffer");
        int n;
        while ((n = input.read(buffer)) != -1) output.write(buffer, 0, n);
    }
}
