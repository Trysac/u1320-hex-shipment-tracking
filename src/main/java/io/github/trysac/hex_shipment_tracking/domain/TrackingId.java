package io.github.trysac.hex_shipment_tracking.domain;

import java.util.Objects;

/**
 * The immutable tracking id value object of a shipment. Valid ids are 1 to {@value #MAX_LENGTH}
 * characters of uppercase letters, digits and inner dashes, starting with a letter or digit.
 *
 * @param value the raw tracking id
 */
public record TrackingId(String value) {

  /** The maximum length of a tracking id. */
  public static final int MAX_LENGTH = 64;

  /** The pattern every valid tracking id matches. */
  public static final String PATTERN = "[A-Z0-9][A-Z0-9-]*";

  /** Validates the id. */
  public TrackingId {
    Objects.requireNonNull(value, "value");
    if (value.isBlank()) {
      throw new IllegalArgumentException("tracking id must not be blank");
    }
    if (value.length() > MAX_LENGTH) {
      throw new IllegalArgumentException(
          "tracking id must be at most " + MAX_LENGTH + " characters");
    }
    if (!value.matches(PATTERN)) {
      throw new IllegalArgumentException("tracking id must match " + PATTERN);
    }
  }

  /**
   * Parses and validates a raw tracking id.
   *
   * @param value the raw id
   * @return the validated value object
   * @throws IllegalArgumentException when the id is malformed
   * @throws NullPointerException when {@code value} is null
   */
  public static TrackingId of(String value) {
    return new TrackingId(value);
  }
}
