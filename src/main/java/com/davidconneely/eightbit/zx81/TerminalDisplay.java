package com.davidconneely.eightbit.zx81;

import com.davidconneely.eightbit.IBus;
import com.davidconneely.eightbit.terminal.TerminalEngine;

class TerminalDisplay {
  private static final int LEN_STATE = 68;
  private static final int SCREEN_ROWS = 24;

  /** Rows in a full frame: the title, borders, blank lines, ZX81 screen and status lines. */
  static final int FULL_ROWS = SCREEN_ROWS + 7;

  /** Resets display attributes, clears the rest of the line, and starts the next. */
  private static final String END_LINE = "\u001B[0m\u001B[K\r\n";

  private static final int[] codepoints = {
    ' ', '▘', '▝', '▀', '▖', '▌', '▞', '▛',
    '▒', 0x1FB8F, 0x1FB8E, '"', '£', '$', ':', '?',
    '(', ')', '>', '<', '=', '+', '-', '*',
    '/', ';', ',', '.', '0', '1', '2', '3',
    '4', '5', '6', '7', '8', '9', 'A', 'B',
    'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J',
    'K', 'L', 'M', 'N', 'O', 'P', 'Q', 'R',
    'S', 'T', 'U', 'V', 'W', 'X', 'Y', 'Z'
  };
  private static final int[] codepoints2 = {
    '█', '▟', '▙', '▄', '▜', '▐', '▚', '▗', 0x1FB90, 0x1FB91, 0x1FB92
  };

  private final TerminalEngine terminal;
  private final StringBuilder frame = new StringBuilder();
  private String state1 = sanitizeState(null), state2 = sanitizeState(null);

  /**
   * @param terminal where the display is shown; it is already using the alternate screen buffer,
   *     with the cursor hidden.
   */
  TerminalDisplay(final TerminalEngine terminal) {
    this.terminal = terminal;
  }

  void state1(final String state) {
    this.state1 = sanitizeState(state);
  }

  void state2(final String state) {
    this.state2 = sanitizeState(state);
  }

  private static String sanitizeState(final String state) {
    StringBuilder sb = new StringBuilder(LEN_STATE);
    if (state != null) {
      for (int i = 0; i < state.length() && i < LEN_STATE; ++i) {
        int ch = state.charAt(i);
        if (ch >= 0x20 && ch <= 0x7E) {
          sb.append((char) ch);
        }
      }
    }
    while (sb.length() < LEN_STATE) {
      sb.append(' ');
    }
    return sb.toString();
  }

  /**
   * Convert a screen from the display file into text and ANSI escapes, and write it to the
   * terminal. The frame starts with an ANSI escape to move to the screen home.
   *
   * <p>The full frame is {@link #FULL_ROWS} rows. If the terminal has fewer, rows are left out, as
   * writing them all would scroll it: first the blank lines, then the title, the borders, the
   * status lines and lastly the top of the ZX81 screen (its input line is at the bottom). The size
   * is read for each frame, so this follows the terminal as it is resized.
   *
   * @param bus interface to read bytes from the display file.
   * @param address address of the display file.
   * @param picture whether the ZX81 is producing a picture; if not (in FAST mode, while a program
   *     runs), the screen is shown in two close shades of grey, so it looks dimmed.
   */
  void renderDFile(final IBus bus, int address, final boolean picture) {
    // Reverse video shows the foreground colour as the paper, and the background as the ink.
    final String paper = picture ? "\u001B[38;5;195m" : "\u001B[38;5;246;48;5;243m";
    final String blankLine =
        "\u001B#6\u001b[38;5;231m│"
            + paper
            + "\u001B[7m                                  \u001B[27;49m\u001B[38;5;231m│";
    final int terminalRows = terminal.getRows();
    final int rows = terminalRows > 0 ? terminalRows : FULL_ROWS; // 0 if the size isn't known
    int ch = bus.cpuReadMemByte(address);
    if ((ch & 0x40) != 0) { // skip any initial byte with bit6 set (usually 0x76 = `HALT`)
      ++address;
    }
    frame.setLength(0);
    frame.append("\u001B[?7l\u001B[H"); // don't wrap lines if the terminal is too narrow
    if (rows >= FULL_ROWS - 2) {
      frame.append("\u001B#6 \u001b[38;5;242msinclair \u001b[38;5;202mZX81").append(END_LINE);
    }
    if (rows >= FULL_ROWS - 3) {
      frame.append("\u001B#6\u001b[38;5;231m╭──────────────────────────────────╮").append(END_LINE);
    }
    if (rows >= FULL_ROWS) {
      frame.append(blankLine).append(END_LINE);
    }
    for (int i = 0; i < SCREEN_ROWS; ++i) {
      final int lineStart = frame.length();
      frame.append("\u001B#6\u001b[38;5;231m│").append(paper).append("\u001B[7m ");
      address = renderLine(bus, address);
      frame.append(" \u001B[27;49m\u001b[38;5;231m│").append(END_LINE);
      if (i < SCREEN_ROWS - rows) {
        frame.setLength(lineStart); // no room for this line
      }
    }
    if (rows >= FULL_ROWS - 1) {
      frame.append(blankLine).append(END_LINE);
    }
    if (rows >= FULL_ROWS - 4) {
      frame.append("\u001B#6\u001b[38;5;231m╰──────────────────────────────────╯").append(END_LINE);
    }
    // 68 x 2 character status area under the main screen area. The lines are set to single width,
    // as
    // they may have been double width before the terminal was resized.
    if (rows >= FULL_ROWS - 5) {
      frame.append("\u001B#5  ").append(state1).append("  ").append(END_LINE);
    }
    if (rows >= FULL_ROWS - 6) {
      frame.append("\u001B#5  ").append(state2).append("  ").append(END_LINE);
    }
    frame.setLength(frame.length() - 2); // no newline after the last line, as it could scroll
    frame.append("\u001B[J\u001B[?7h"); // clear anything below, left from a larger frame
    final var out = terminal.writer();
    out.append(frame);
    out.flush();
  }

  /**
   * Convert a line from the display file into text and ANSI escapes, and add it to the frame.
   * Inverse video mode is always reset at the end of the line. Any bytes with bit 6 set (usually
   * 0x76) end the line.
   *
   * @param bus interface to read bytes from the display file.
   * @param address address of start of line.
   * @return int address to continue next line from.
   */
  private int renderLine(final IBus bus, int address) {
    boolean inverted = true;
    int column = 0;
    while (column < 33) {
      int ch = bus.cpuReadMemByte(address++);
      if ((ch & 0x40) != 0 || column == 32)
        break; // end translation if bit6 set (usually 0x76 = `HALT`), or line is too long.
      int index = ch & 0x3F;
      boolean inverse =
          (ch & 0x80) == 0
              || index
                  <= 10; // inverse video unless bit7 set (except for pre-inverted block graphics).
      if (inverted != inverse) {
        frame.append(inverse ? "\u001B[7m" : "\u001B[27m");
        inverted = inverse;
      }
      frame.appendCodePoint(
          ((ch & 0x80) != 0 && index <= 10) ? codepoints2[index] : codepoints[index]);
      ++column;
    }
    if (!inverted) {
      frame.append("\u001B[7m");
    }
    while (column < 32) { // only used with collapsed display file.
      frame.append(' ');
      ++column;
    }
    return address;
  }
}
