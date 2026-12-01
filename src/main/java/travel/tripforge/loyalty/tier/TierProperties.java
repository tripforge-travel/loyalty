package travel.tripforge.loyalty.tier;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Loyalty rules from config: the earn rate and the tiers. */
@ConfigurationProperties(prefix = "loyalty")
public record TierProperties(Earn earn, List<Tier> tiers, @DefaultValue("10") int recentTransactions) {

    public TierProperties {
        if (earn == null) {
            earn = new Earn(BigDecimal.ONE);
        }
        if (tiers == null || tiers.isEmpty()) {
            tiers = List.of(new Tier("BLUE", 0, BigDecimal.ZERO));
        }
        tiers = tiers.stream().sorted(Comparator.comparingLong(Tier::minPoints)).toList();
    }

    public record Earn(@DefaultValue("1") BigDecimal pointsPerCurrencyUnit) {
    }

    public record Tier(String name, long minPoints, @DefaultValue("0") BigDecimal discountPercent) {
    }
}
