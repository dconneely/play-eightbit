package com.davidconneely.eightbit.terminal.jline;

import com.davidconneely.eightbit.terminal.TerminalEngine;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.InfoCmp.Capability;
import org.jline.utils.NonBlocking;
import org.jline.utils.NonBlockingInputStream;

/** A {@link TerminalEngine} implemented on top of the JLine terminal library. */
public class JLineTerminalEngine implements TerminalEngine {
  private final Terminal terminal;
  private final NonBlockingInputStream inputStream;
  private final Attributes savedAttributes;
  private Runnable onInterrupt;
  private Runnable onResize;

  /**
   * Acquire the system terminal, enter raw mode and the alternate screen buffer, and install
   * SIGINT/SIGWINCH handlers.
   *
   * @throws IOException if the underlying terminal cannot be opened.
   */
  public JLineTerminalEngine() throws IOException {
    // UTF-8 whatever the platform default, so input bytes can be decoded the same way everywhere.
    this.terminal =
        TerminalBuilder.builder()
            .system(true)
            .nativeSignals(true)
            .encoding(StandardCharsets.UTF_8)
            .build();
    this.savedAttributes = terminal.enterRawMode();
    final var attr = terminal.getAttributes();
    attr.setLocalFlag(Attributes.LocalFlag.ISIG, true);
    terminal.setAttributes(attr);
    terminal.puts(Capability.enter_ca_mode);
    terminal.puts(Capability.clear_screen);
    terminal.puts(Capability.cursor_invisible);
    terminal.flush();

    this.inputStream = NonBlocking.nonBlocking("terminal", terminal.input());

    terminal.handle(
        Terminal.Signal.INT,
        _ -> {
          if (onInterrupt != null) {
            onInterrupt.run();
          }
        });
    terminal.handle(
        Terminal.Signal.WINCH,
        _ -> {
          if (onResize != null) {
            onResize.run();
          }
        });
  }

  @Override
  public int getRows() {
    return terminal.getRows();
  }

  @Override
  public int getColumns() {
    return terminal.getColumns();
  }

  @Override
  public PrintWriter writer() {
    return terminal.writer();
  }

  @Override
  public int readKey(long timeoutMs) throws IOException {
    return inputStream.read(timeoutMs);
  }

  @Override
  public void onInterrupt(Runnable handler) {
    this.onInterrupt = handler;
  }

  @Override
  public void onResize(Runnable handler) {
    this.onResize = handler;
  }

  @Override
  public void close() {
    try {
      terminal.writer().print("\033[0m"); // reset display attributes
      terminal.puts(Capability.cursor_normal);
      terminal.puts(Capability.exit_ca_mode);
      terminal.flush();
      terminal.setAttributes(savedAttributes);
      terminal.close();
    } catch (IllegalStateException | IOException e) {
      // Ignore
    }
  }
}
