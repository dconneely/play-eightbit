package com.davidconneely.eightbit.zx81;

/**
 * A key typed at the terminal.
 *
 * @param ch the character typed. Arrow keys are {@code '←'}, {@code '↑'}, {@code '→'} and {@code
 *     '↓'}, Backspace is DEL (0x7F), and Alt with a digit key is {@link #MODIFIED_DIGIT_0} plus the
 *     digit. 0 if the key doesn't type a character.
 */
record HostKey(int ch) {
  /**
   * {@link #ch} is this plus the digit, for Alt held with a digit key. Beyond the range of Unicode
   * code points, so it can't be mistaken for a character.
   */
  static final int MODIFIED_DIGIT_0 = 0x110000;
}
