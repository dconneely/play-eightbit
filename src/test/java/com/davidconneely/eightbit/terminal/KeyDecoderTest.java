package com.davidconneely.eightbit.terminal;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

final class KeyDecoderTest {
  /** Input with the given bytes, where -2 stands for a read that times out, and which then ends. */
  private static KeyDecoder.ByteReader input(final int... bytes) {
    final int[] position = {0};
    return _ -> position[0] < bytes.length ? bytes[position[0]++] : TerminalEngine.EOF;
  }

  private static byte[] bytes(final String text) {
    return text.getBytes(StandardCharsets.UTF_8);
  }

  @Test
  void characterIsOneByte() throws IOException {
    final KeyDecoder.ByteReader in = input('a', 'b');
    assertArrayEquals(bytes("a"), KeyDecoder.decodeSequence(in, 0L));
    assertArrayEquals(bytes("b"), KeyDecoder.decodeSequence(in, 0L));
    assertNull(KeyDecoder.decodeSequence(in, 0L));
  }

  @Test
  void utf8CharacterIsOneSequence() throws IOException {
    final KeyDecoder.ByteReader in = input(0xC2, 0xA3, 'a'); // '£'
    assertArrayEquals(bytes("£"), KeyDecoder.decodeSequence(in, 0L));
    assertArrayEquals(bytes("a"), KeyDecoder.decodeSequence(in, 0L));
  }

  @Test
  void escapeSequenceIsReadToItsFinalByte() throws IOException {
    final KeyDecoder.ByteReader in = input(27, '[', '1', ';', '5', 'C', 'a');
    assertArrayEquals(bytes("\u001B[1;5C"), KeyDecoder.decodeSequence(in, 0L));
    assertArrayEquals(bytes("a"), KeyDecoder.decodeSequence(in, 0L));
  }

  @Test
  void escapeWithAnotherKeyIsOneSequence() throws IOException {
    final KeyDecoder.ByteReader in = input(27, '3', 'a');
    assertArrayEquals(bytes("\u001B3"), KeyDecoder.decodeSequence(in, 0L));
    assertArrayEquals(bytes("a"), KeyDecoder.decodeSequence(in, 0L));
  }

  @Test
  void escapeFollowedByTimeoutIsEscapeByItself() throws IOException {
    final KeyDecoder.ByteReader in = input(27, TerminalEngine.TIMEOUT, '[');
    assertArrayEquals(bytes("\u001B"), KeyDecoder.decodeSequence(in, 0L));
    assertArrayEquals(bytes("["), KeyDecoder.decodeSequence(in, 0L));
  }

  @Test
  void timeoutBeforeFirstByteIsNoKey() throws IOException {
    final KeyDecoder.ByteReader in = input(TerminalEngine.TIMEOUT, 'a');
    assertNull(KeyDecoder.decodeSequence(in, 1L));
    assertArrayEquals(bytes("a"), KeyDecoder.decodeSequence(in, 1L));
  }

  @Test
  void waitingIndefinitelyIgnoresTimeouts() throws IOException {
    final KeyDecoder.ByteReader in = input(TerminalEngine.TIMEOUT, 'a');
    assertArrayEquals(bytes("a"), KeyDecoder.decodeSequence(in, 0L));
  }
}
