package travel.tripforge.loyalty.events;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import travel.tripforge.loyalty.account.PointsChanged;

/** Publishes {@code loyalty.points-changed} once the change is committed, keyed by customer. */
@Component
public class PointsChangedPublisher {

    public static final String TOPIC = "loyalty.points-changed";

    private final KafkaTemplate<String, Object> kafka;

    public PointsChangedPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(PointsChanged event) {
        kafka.send(TOPIC, event.customerId(), event);
    }
}
