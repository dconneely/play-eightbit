package com.davidconneely.eightbit.terminal;

import java.io.IOException;
import java.io.PrintWriter;

/**
 * A facade for the underlying terminal implementation (e.g. JLine). This completely isolates the
 * application from the underlying terminal library dependencies.
 */
public interface TerminalEngine extends AutoCloseable {
  /** {@link #readKey(long)} returns this at the end of input. */
  int EOF = -1;

  /** {@link #readKey(long)} returns this if no key arrives before the timeout. */
  int TIMEOUT = -2;

  /**
   * Current terminal height.
   *
   * @return number of rows.
   */
  int getRows();

  /**
   * Current terminal width.
   *
   * @return number of columns.
   */
  int getColumns();

  /**
   * The writer to send output through.
   *
   * @return a writer for the terminal's output stream.
   */
  PrintWriter writer();

  /**
   * Read a single byte of input, blocking until one is available or the timeout expires. Keys other
   * than characters arrive as VT escape sequences, on every platform.
   *
   * @param timeoutMs how long to wait, in milliseconds; {@code 0} or less to wait indefinitely.
   * @return the byte read, {@link #EOF} at the end of input, or {@link #TIMEOUT} on timeout.
   * @throws IOException if the underlying terminal read fails.
   */
  int readKey(long timeoutMs) throws IOException;

  /**
   * Register a callback invoked when the user sends an interrupt (e.g. Ctrl+C).
   *
   * @param handler the callback to run.
   */
  void onInterrupt(Runnable handler);

  /**
   * Register a callback invoked when the terminal is resized.
   *
   * @param handler the callback to run.
   */
  void onResize(Runnable handler);

  /** Release the underlying terminal resources and restore its prior state. */
  @Override
  void close();
}
