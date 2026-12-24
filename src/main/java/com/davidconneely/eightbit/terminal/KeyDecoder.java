package com.davidconneely.eightbit.terminal;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Splits a terminal's input into the byte sequences for each key: a single byte, a UTF-8 character,
 * or an escape sequence. The bytes are not interpreted.
 */
public final class KeyDecoder {
  /** Where input bytes are read from, as {@link TerminalEngine#readKey(long)} reads them. */
  @FunctionalInterface
  public interface ByteReader {
    /**
     * @param timeoutMs how long to wait, in milliseconds; {@code 0} or less to wait indefinitely.
     * @return the byte read, or a negative value at the end of input or on timeout.
     */
    int read(long timeoutMs) throws IOException;
  }

  /** How long to wait for the rest of an escape sequence or UTF-8 character. */
  private static final long FOLLOWING_BYTE_MILLIS = 10L;

  /**
   * Read the bytes for the next key. Escape sequences are read to their end, so the keys they stand
   * for (such as function keys) don't type the rest of the sequence.
   *
   * @param reader where to read the bytes from.
   * @param timeoutMs how long to wait for the first byte, in milliseconds; {@code 0} or less to
   *     wait indefinitely.
   * @return the bytes for the key, or null if there was none before the timeout, or at the end of
   *     input.
   */
  public static byte[] decodeSequence(final ByteReader reader, final long timeoutMs)
      throws IOException {
    int first;
    do {
      first = reader.read(timeoutMs);
    } while (first == TerminalEngine.TIMEOUT && timeoutMs <= 0L);
    if (first < 0) {
      return null;
    }
    final var bos = new ByteArrayOutputStream();
    bos.write(first);
    if (first == 27) { // ESC sequence
      final int next = reader.read(FOLLOWING_BYTE_MILLIS);
      if (next >= 0) {
        bos.write(next);
        if (next == '[' || next == 'O') { // CSI and SS3 sequences end with a byte from 0x40 to 0x7E
          while (true) {
            final int seq = reader.read(FOLLOWING_BYTE_MILLIS);
            if (seq < 0) {
              break;
            }
            bos.write(seq);
            if (seq >= 0x40 && seq <= 0x7E) {
              break;
            }
          }
        }
      }
    } else if ((first & 0x80) != 0) {
      // UTF-8 sequence
      int len = 0;
      if ((first & 0xE0) == 0xC0) {
        len = 1;
      } else if ((first & 0xF0) == 0xE0) {
        len = 2;
      } else if ((first & 0xF8) == 0xF0) {
        len = 3;
      }
      for (int i = 0; i < len; i++) {
        final int follow = reader.read(FOLLOWING_BYTE_MILLIS);
        if (follow < 0) {
          break;
        }
        bos.write(follow);
      }
    }
    return bos.toByteArray();
  }

  private KeyDecoder() {}
}
