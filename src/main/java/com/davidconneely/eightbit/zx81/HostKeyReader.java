package com.davidconneely.eightbit.zx81;

import com.davidconneely.eightbit.terminal.KeyDecoder;
import java.io.IOException;

/** Reads keys from a terminal's input, which is UTF-8 text with VT escape sequences for keys. */
final class HostKeyReader {
  private HostKeyReader() {}

  /**
   * Wait for the next key, and read it. Keys that escape sequences stand for are ignored (read as
   * 0), except that arrow keys read as arrow characters, and Alt with a digit (ESC and the digit)
   * as {@link HostKey#MODIFIED_DIGIT_0} plus the digit.
   *
   * @return the key, or null at the end of input.
   */
  static HostKey readKey(final KeyDecoder.ByteReader in) throws IOException {
    final byte[] bytes = KeyDecoder.decodeSequence(in, 0L);
    return bytes != null ? new HostKey(toKey(bytes)) : null;
  }

  /** The {@link HostKey#ch()} for the bytes of a key. */
  static int toKey(final byte[] bytes) {
    final int first = bytes[0] & 0xFF;
    if (first == 27) {
      return escapeSequenceKey(bytes);
    } else if (first >= 0x80) {
      return utf8CodePoint(bytes);
    }
    return first;
  }

  private static int escapeSequenceKey(final byte[] bytes) {
    if (bytes.length == 1) {
      return 27; // the Esc key by itself
    }
    final int next = bytes[1];
    if (next >= '0' && next <= '9' && bytes.length == 2) {
      return HostKey.MODIFIED_DIGIT_0 + next - '0';
    } else if (next != '[' && next != 'O' || bytes.length < 3) {
      return 0; // Alt with another key, or an incomplete sequence
    }
    return switch (bytes[bytes.length - 1]) {
      case 'A' -> '↑';
      case 'B' -> '↓';
      case 'C' -> '→';
      case 'D' -> '←';
      default -> 0;
    };
  }

  /** The code point of a UTF-8 character, or 0 if it isn't valid. */
  private static int utf8CodePoint(final byte[] bytes) {
    final int first = bytes[0] & 0xFF;
    final int length;
    int codePoint;
    if ((first & 0xE0) == 0xC0) {
      length = 1;
      codePoint = first & 0x1F;
    } else if ((first & 0xF0) == 0xE0) {
      length = 2;
      codePoint = first & 0x0F;
    } else if ((first & 0xF8) == 0xF0) {
      length = 3;
      codePoint = first & 0x07;
    } else {
      return 0;
    }
    if (bytes.length != length + 1) {
      return 0;
    }
    for (int i = 1; i <= length; ++i) {
      final int next = bytes[i] & 0xFF;
      if ((next & 0xC0) != 0x80) {
        return 0;
      }
      codePoint = (codePoint << 6) | (next & 0x3F);
    }
    return codePoint;
  }
}
