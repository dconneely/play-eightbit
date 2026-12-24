package com.davidconneely.eightbit.zx81;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.davidconneely.eightbit.SimpleBus;
import com.davidconneely.eightbit.terminal.TerminalEngine;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

final class TerminalDisplayTest {
  private static final int DISPLAY_FILE = 0x4000;

  private final SimpleBus bus = new SimpleBus();
  private final FakeTerminal terminal = new FakeTerminal();
  private final TerminalDisplay display = new TerminalDisplay(terminal);

  /** A collapsed display file, with a different letter (A to X) on each line. */
  @BeforeEach
  void setUp() {
    int address = DISPLAY_FILE;
    bus.rawWriteMemByte(address++, 0x76);
    for (int i = 0; i < 24; ++i) {
      bus.rawWriteMemByte(address++, 38 + i);
      bus.rawWriteMemByte(address++, 0x76);
    }
    display.state1("state one");
    display.state2("state two");
  }

  /** The lines of a frame, without ANSI escapes. */
  private List<String> render(final int rows) {
    terminal.rows = rows;
    terminal.out.getBuffer().setLength(0);
    display.renderDFile(bus, DISPLAY_FILE, true);
    final String text =
        terminal.out.toString().replaceAll("\u001B(\\[[?0-9;]*[A-Za-z]|#[0-9])", "");
    return List.of(text.split("\r\n", -1));
  }

  private static boolean hasLine(final List<String> lines, final String text) {
    return lines.stream().anyMatch(line -> line.contains(text));
  }

  @Test
  void frameNeverHasMoreLinesThanTheTerminal() {
    for (int rows = 1; rows <= 40; ++rows) {
      assertEquals(Math.min(rows, TerminalDisplay.FULL_ROWS), render(rows).size(), "rows: " + rows);
    }
  }

  @Test
  void leavesOutTheLeastUsefulLinesFirst() {
    assertTrue(hasLine(render(29), "sinclair ZX81"));
    assertFalse(hasLine(render(28), "sinclair ZX81"));
    assertTrue(hasLine(render(27), "╰"));
    assertFalse(hasLine(render(26), "╰"));
    assertTrue(hasLine(render(26), "state one"));
    assertFalse(hasLine(render(25), "state one"));
    assertTrue(hasLine(render(25), "state two"));
    assertFalse(hasLine(render(24), "state two"));
  }

  @Test
  void keepsTheWholeScreenDownTo24RowsThenItsBottomLines() {
    final List<String> whole = render(24);
    assertTrue(whole.getFirst().startsWith("│ A "), whole.getFirst());
    assertTrue(whole.getLast().startsWith("│ X "), whole.getLast());
    final List<String> cropped = render(10);
    assertTrue(cropped.getFirst().startsWith("│ O "), cropped.getFirst());
    assertTrue(cropped.getLast().startsWith("│ X "), cropped.getLast());
  }

  @Test
  void showsTheFullFrameIfTheSizeIsNotKnown() {
    assertEquals(TerminalDisplay.FULL_ROWS, render(0).size());
  }

  /** Keeps what is written to it. */
  private static final class FakeTerminal implements TerminalEngine {
    private final StringWriter out = new StringWriter();
    private final PrintWriter writer = new PrintWriter(out);
    private int rows;

    @Override
    public int getRows() {
      return rows;
    }

    @Override
    public int getColumns() {
      return 80;
    }

    @Override
    public PrintWriter writer() {
      return writer;
    }

    @Override
    public int readKey(final long timeoutMs) {
      return EOF;
    }

    @Override
    public void onInterrupt(final Runnable handler) {}

    @Override
    public void onResize(final Runnable handler) {}

    @Override
    public void close() {}
  }
}
