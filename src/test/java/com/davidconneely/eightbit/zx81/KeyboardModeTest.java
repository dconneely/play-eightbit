package com.davidconneely.eightbit.zx81;

import static com.davidconneely.eightbit.zx81.KeyboardMode.CONVENIENCE;
import static com.davidconneely.eightbit.zx81.KeyboardMode.GAMING;
import static com.davidconneely.eightbit.zx81.KeyboardMode.NATIVE;
import static com.davidconneely.eightbit.zx81.KeyboardMode.key;
import static com.davidconneely.eightbit.zx81.KeyboardMode.shifted;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class KeyboardModeTest {
  private static long typed(final KeyboardMode mode, final int ch) {
    return mode.keys(new HostKey(ch));
  }

  @Test
  void keysAreInTheirMatrixPlaces() {
    assertEquals(KeyboardBuffer.key(0, 0) | KeyboardBuffer.key(0, 1), shifted('Z'));
    assertEquals(KeyboardBuffer.key(3, 0), key('1'));
    assertEquals(KeyboardBuffer.key(4, 0), key('0'));
    assertEquals(KeyboardBuffer.key(4, 4), key('6'));
    assertEquals(KeyboardBuffer.key(6, 0), key('\n'));
    assertEquals(KeyboardBuffer.key(7, 0), key(' '));
    assertEquals(KeyboardBuffer.key(7, 4), key('B'));
  }

  @Test
  void nativeCharactersAreKeysOnUsKeyboard() {
    assertEquals(key('A'), typed(NATIVE, 'a'));
    assertEquals(shifted('A'), typed(NATIVE, 'A'));
    assertEquals(key('7'), typed(NATIVE, '7'));
    assertEquals(shifted('8'), typed(NATIVE, '*'), "Shift+8 is the ZX81's right arrow");
    assertEquals(shifted('2'), typed(NATIVE, '@'), "Shift+2 is AND");
    assertEquals(shifted('.'), typed(NATIVE, ','));
    assertEquals(key('\n'), typed(NATIVE, '\r'));
    assertEquals(shifted('0'), typed(NATIVE, 0x7F), "Backspace is RUBOUT");
    assertEquals(shifted('5'), typed(NATIVE, '←'));
    assertEquals(0L, typed(NATIVE, '"'));
  }

  @Test
  void nativeKeysAreKeysInTheSamePlace() {
    // Terminals report the characters typed, not the keys, so these are for a US keyboard.
    assertEquals(shifted('2'), typed(NATIVE, '@'), "Shift+2 is AND");
    assertEquals(key('Q'), typed(NATIVE, 'q'));
    assertEquals(shifted('.'), typed(NATIVE, '>'), "Shift+'.'");
    assertEquals(key('\n'), typed(NATIVE, '\r'), "Shift+Enter types the same as Enter");
    assertEquals(shifted('\n'), typed(NATIVE, 0x06), "Ctrl+F is FUNCTION");
    assertEquals(key('5'), typed(NATIVE, '5'), "numeric keypad 5");
    assertEquals(shifted('5'), typed(NATIVE, '←'));
  }

  @Test
  void convenienceCharactersAreTheZx81CharactersTheyLookLike() {
    assertEquals(key('P'), typed(CONVENIENCE, 'p'));
    assertEquals(key('P'), typed(CONVENIENCE, 'P'), "only capital letters");
    assertEquals(shifted('B'), typed(CONVENIENCE, '*'));
    assertEquals(shifted('P'), typed(CONVENIENCE, '"'));
    assertEquals(shifted('U'), typed(CONVENIENCE, '$'));
    assertEquals(shifted('H'), typed(CONVENIENCE, '^'), "**");
    assertEquals(shifted(' '), typed(CONVENIENCE, '£'));
    assertEquals(shifted('.'), typed(CONVENIENCE, ','));
    assertEquals(key('.'), typed(CONVENIENCE, '.'));
    assertEquals(shifted('8'), typed(CONVENIENCE, '→'));
    assertEquals(0L, typed(CONVENIENCE, '@'));
  }

  @Test
  void controlKeysAreZx81Modes() {
    for (final KeyboardMode mode : KeyboardMode.values()) {
      assertEquals(shifted('1'), typed(mode, 0x05), "Ctrl+E is EDIT");
      assertEquals(shifted('\n'), typed(mode, 0x06), "Ctrl+F is FUNCTION");
      assertEquals(shifted('9'), typed(mode, 0x07), "Ctrl+G is GRAPHICS");
    }
  }

  @Test
  void gamingArrowsAreUnshiftedDigits() {
    assertEquals(key('5'), typed(GAMING, '←'));
    assertEquals(key('6'), typed(GAMING, '↓'));
    assertEquals(key('7'), typed(GAMING, '↑'));
    assertEquals(key('8'), typed(GAMING, '→'));
    assertEquals(shifted('A'), typed(GAMING, 'A'), "otherwise native");
  }

  @Test
  void modesCycle() {
    assertEquals(NATIVE, CONVENIENCE.next());
    assertEquals(GAMING, NATIVE.next());
    assertEquals(CONVENIENCE, GAMING.next());
  }
}
