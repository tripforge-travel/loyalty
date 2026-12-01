package travel.tripforge.loyalty.web;

import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/**
 * POST /accounts/{customerId}/earn. Give either {@code points}, or an {@code amount} to convert at
 * the earn rate. {@code reference} makes the call idempotent (a repeat with the same one is a no-op).
 */
public record EarnRequest(@Positive Long points, @Positive BigDecimal amount, String bookingId, String reference,
                          String description) {
}
