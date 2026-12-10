/* SPDX-License-Identifier: Apache-2.0 */
package com.netflix.conductor.tasks.http;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/** Counts actual response bytes, including chunked responses. Never silently truncates. */
public final class BoundedResponseStream extends InputStream {
    private final InputStream source;
    private long remaining;

    public BoundedResponseStream(InputStream source, long maxBytes) {
        this.source = Objects.requireNonNull(source);
        if (maxBytes < 0 || maxBytes == Long.MAX_VALUE) throw new IllegalArgumentException("Invalid response limit");
        remaining = maxBytes;
    }

    @Override public int read() throws IOException {
        int result = source.read();
        if (result != -1) consume(1);
        return result;
    }

    @Override public int read(byte[] b, int off, int len) throws IOException {
        Objects.checkFromIndexSize(off, len, b.length);
        if (len == 0) return 0;
        int count = source.read(b, off, (int)Math.min(len, remaining + 1));
        if (count > 0) consume(count);
        return count;
    }

    private void consume(int count) throws IOException {
        if (count > remaining) {
            remaining = 0;
            source.close();
            throw new IOException("HTTP response exceeds configured limit");
        }
        remaining -= count;
    }

    @Override public void close() throws IOException { source.close(); }
}
