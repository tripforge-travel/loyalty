package travel.tripforge.loyalty.tier;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class TiersTest {

    private final Tiers tiers = new Tiers(new TierProperties(null, List.of(
            new TierProperties.Tier("GOLD", 50_000, new BigDecimal("5")),
            new TierProperties.Tier("BLUE", 0, BigDecimal.ZERO),
            new TierProperties.Tier("SILVER", 10_000, new BigDecimal("2"))), 10));

    @Test
    void picksTheHighestTierReached() {
        assertThat(tiers.forPoints(0).name()).isEqualTo("BLUE");
        assertThat(tiers.forPoints(9_999).name()).isEqualTo("BLUE");
        assertThat(tiers.forPoints(10_000).name()).isEqualTo("SILVER");
        assertThat(tiers.forPoints(1_000_000).name()).isEqualTo("GOLD");
    }

    @Test
    void knowsTheNextTier() {
        assertThat(tiers.next(12_000)).hasValueSatisfying(t -> assertThat(t.name()).isEqualTo("GOLD"));
        assertThat(tiers.next(60_000)).isEmpty();
    }

    @Test
    void unknownTierNameFallsBackToTheBaseTier() {
        assertThat(tiers.byName("DIAMOND").name()).isEqualTo("BLUE");
    }
}
