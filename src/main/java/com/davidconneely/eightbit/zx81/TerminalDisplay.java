package com.davidconneely.eightbit.zx81;

import com.davidconneely.eightbit.IBus;
import com.davidconneely.eightbit.terminal.TerminalEngine;

class TerminalDisplay {
  private static final int LEN_STATE = 68;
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
   * terminal. The frame starts with an ANSI escape to move to the screen home. Always tries to show
   * 24 lines.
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
            + "\u001B[7m                                  \u001B[27;49m\u001B[38;5;231m│\u001B[0m\u001B[K\n";
    int ch = bus.cpuReadMemByte(address);
    if ((ch & 0x40) != 0) { // skip any initial byte with bit6 set (usually 0x76 = `HALT`)
      ++address;
    }
    frame.setLength(0);
    frame.append(
        "\u001B[H\u001B#6 \u001b[38;5;242msinclair \u001b[38;5;202mZX81\u001B[0m\u001B[K\r\n");
    frame.append(
        "\u001B#6\u001b[38;5;231m╭──────────────────────────────────╮\u001B[0m\u001B[K\r\n");
    frame.append(blankLine);
    for (int i = 0; i < 24; ++i) {
      frame.append("\u001B#6\u001b[38;5;231m│").append(paper).append("\u001B[7m ");
      address = renderLine(bus, address);
      frame.append(" \u001B[27;49m\u001b[38;5;231m│\u001B[0m\u001B[K\r\n");
    }
    frame.append(blankLine);
    frame.append(
        "\u001B#6\u001b[38;5;231m╰──────────────────────────────────╯\u001B[0m\u001B[K\r\n");
    // 68 x 2 character status area under the main screen area.
    frame.append("  ").append(state1).append("  \u001B[0m\u001B[K\r\n");
    frame.append("  ").append(state2).append("  \u001B[0m\u001B[K");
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
