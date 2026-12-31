/*
 * SPDX-FileCopyrightText: Copyright (c) 2014-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package org.takes.rs;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.cactoos.bytes.BytesOf;
import org.cactoos.scalar.LengthOf;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.IsEqual;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Test case for {@link RsBody.TempFile}.
 *
 * @since 1.15
 */
final class RsBodyTempFileTest {

    @Test
    void returnsCorrectInputWithStream() throws Exception {
        final byte[] bytes =
            new BytesOf("Stream returnsCorrectInput!").asBytes();
        MatcherAssert.assertThat(
            "Body content of Body.TempFile doesn't provide the correct bytes",
            new BytesOf(
                new RsBody.TempFile(new RsBody.ByteArray(bytes))
            ).asBytes(),
            new IsEqual<>(bytes)
        );
    }

    @Test
    void returnsCorrectLengthWithTempFile() throws Exception {
        final byte[] bytes =
            new BytesOf("TempFile returnsCorrectLength!").asBytes();
        MatcherAssert.assertThat(
            "Body content of Body.TempFile doesn't have the correct length",
            new LengthOf(
                new RsBody.TempFile(new RsBody.ByteArray(bytes))
            ).value(),
            new IsEqual<>((long) bytes.length)
        );
    }

    @Test
    void rethrowsFailedCopyInsteadOfServingPartialBody() throws Exception {
        final RsBody.TempFile body = new RsBody.TempFile(
            new RsBody.Stream(
                new RsBodyTempFileTest.DefectiveStream(
                    "AB".getBytes(StandardCharsets.US_ASCII)
                )
            )
        );
        Assertions.assertThrows(IOException.class, body::stream);
        Assertions.assertThrows(
            IOException.class,
            () -> MatcherAssert.assertThat(
                "TempFile must not serve the partially copied body",
                new BytesOf(body).asBytes(),
                new IsEqual<>("AB".getBytes(StandardCharsets.US_ASCII))
            )
        );
        Assertions.assertThrows(
            IOException.class,
            () -> MatcherAssert.assertThat(
                "TempFile must not report the length of the partial body",
                new LengthOf(body).value(),
                new IsEqual<>(2L)
            )
        );
    }

    /**
     * An input stream that delivers its bytes on the first bulk read and
     * fails on the next one, imitating an interrupted source.
     *
     * @since 2.0
     */
    private static final class DefectiveStream extends InputStream {

        /**
         * The bytes served by the first read.
         */
        private final byte[] first;

        /**
         * Whether the first read already happened.
         */
        private boolean delivered;

        /**
         * Ctor.
         *
         * @param bytes The bytes to serve on the first read
         */
        DefectiveStream(final byte[] bytes) {
            this.first = bytes.clone();
            this.delivered = false;
        }

        @Override
        public int read() throws IOException {
            throw new IOException("Single-byte read is not supported here");
        }

        @Override
        public int read(final byte[] data, final int offset, final int length)
            throws IOException {
            if (this.delivered) {
                throw new IOException("Stream failed after the first read");
            }
            this.delivered = true;
            System.arraycopy(
                this.first,
                0,
                data,
                offset,
                this.first.length
            );
            return this.first.length;
        }
    }
}
