package travel.tripforge.loyalty.tier;

import java.math.BigDecimal;

/** GET /tiers/{customerId}: what pricing needs for a tier discount. */
public record TierView(String customerId, String tier, BigDecimal discountPercent) {
}
