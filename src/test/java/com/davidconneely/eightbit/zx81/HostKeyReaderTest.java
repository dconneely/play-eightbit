package com.davidconneely.eightbit.zx81;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.davidconneely.eightbit.terminal.KeyDecoder;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

final class HostKeyReaderTest {
  /** Input that has the given bytes, then ends. */
  private static KeyDecoder.ByteReader input(final byte[] typed) {
    final InputStream in = new ByteArrayInputStream(typed);
    return _ -> in.read();
  }

  /** Read all the keys typed in the given input, as their characters. */
  private static String keys(final String typed) throws IOException {
    final KeyDecoder.ByteReader in = input(typed.getBytes(StandardCharsets.UTF_8));
    final StringBuilder keys = new StringBuilder();
    HostKey key;
    while ((key = HostKeyReader.readKey(in)) != null) {
      keys.appendCodePoint(key.ch() >= HostKey.MODIFIED_DIGIT_0 ? '#' : key.ch());
    }
    return keys.toString();
  }

  @Test
  void charactersAreKeys() throws IOException {
    assertEquals("ab\r", keys("ab\r"));
  }

  @Test
  void utf8CharacterIsOneKey() throws IOException {
    assertEquals("£", keys("£"));
  }

  @Test
  void arrowKeysAreArrows() throws IOException {
    assertEquals("↑↓→←", keys("\u001B[A\u001B[B\u001B[C\u001BOD"));
  }

  @Test
  void modifiedArrowKeysAreArrows() throws IOException {
    assertEquals("→", keys("\u001B[1;5C"));
  }

  @Test
  void otherSequencesAreReadToTheirEnd() throws IOException {
    assertEquals("\0a\0b", keys("\u001B[15~a\u001BOPb")); // F5, then F1
  }

  @Test
  void altWithDigitIsModifiedDigit() throws IOException {
    final KeyDecoder.ByteReader in = input(new byte[] {27, '3'});
    assertEquals(HostKey.MODIFIED_DIGIT_0 + 3, HostKeyReader.readKey(in).ch());
    assertNull(HostKeyReader.readKey(in));
  }

  @Test
  void escapeByItselfIsEscape() throws IOException {
    assertEquals("\u001B", keys("\u001B"));
  }

  @Test
  void escapeFollowedByTimeoutIsEscape() throws IOException {
    final byte[] typed = {27, 'a'};
    final int[] position = {0};
    // Each byte arrives only after a read has timed out waiting for it.
    final boolean[] timedOut = {false};
    final KeyDecoder.ByteReader in =
        timeoutMs -> {
          if (position[0] >= typed.length) {
            return -1;
          } else if (timeoutMs > 0L && !timedOut[0]) {
            timedOut[0] = true;
            return -2;
          }
          timedOut[0] = false;
          return typed[position[0]++];
        };
    assertEquals(27, HostKeyReader.readKey(in).ch());
    assertEquals('a', HostKeyReader.readKey(in).ch());
  }
}
