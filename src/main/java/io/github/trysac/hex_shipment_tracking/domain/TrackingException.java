package io.github.trysac.hex_shipment_tracking.domain;

/**
 * Base error of this library. Every domain and application error extends it, so callers can catch
 * one stable type and branch on the machine-readable {@link #getCode()}.
 */
public abstract class TrackingException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the error.
   *
   * @param message a message that never contains secrets nor more than 200 characters of input
   */
  protected TrackingException(String message) {
    super(message);
  }

  /**
   * Returns the stable machine-readable code of the concrete error.
   *
   * @return the error code
   */
  public abstract String getCode();
}
