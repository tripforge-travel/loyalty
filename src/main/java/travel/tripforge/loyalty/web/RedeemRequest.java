package travel.tripforge.loyalty.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** POST /accounts/{customerId}/redeem. {@code reference} makes the call idempotent. */
public record RedeemRequest(@NotNull @Positive Long points, String reference, String description) {
}
