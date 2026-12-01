package travel.tripforge.loyalty.tier;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Which tier a number of lifetime points reaches, and what comes next. */
@Component
public class Tiers {

    private final List<TierProperties.Tier> tiers;

    public Tiers(TierProperties props) {
        this.tiers = props.tiers();
    }

    public TierProperties.Tier base() {
        return tiers.get(0);
    }

    public TierProperties.Tier forPoints(long lifetimePoints) {
        TierProperties.Tier reached = base();
        for (TierProperties.Tier tier : tiers) {
            if (lifetimePoints >= tier.minPoints()) {
                reached = tier;
            }
        }
        return reached;
    }

    public TierProperties.Tier byName(String name) {
        return tiers.stream().filter(t -> t.name().equals(name)).findFirst().orElse(base());
    }

    public Optional<TierProperties.Tier> next(long lifetimePoints) {
        return tiers.stream().filter(t -> t.minPoints() > lifetimePoints).findFirst();
    }
}
