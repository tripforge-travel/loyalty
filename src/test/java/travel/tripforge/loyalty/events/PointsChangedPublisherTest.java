package travel.tripforge.loyalty.events;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import travel.tripforge.loyalty.account.PointsChanged;
import travel.tripforge.loyalty.account.TransactionType;

class PointsChangedPublisherTest {

    @Test
    @SuppressWarnings("unchecked")
    void publishesKeyedByCustomer() {
        KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
        PointsChanged event = new PointsChanged("e-1", "cust-1", TransactionType.EARN, 10, 10, 10, "BLUE", "BLUE",
                "b-1", "booking:b-1:earn", Instant.EPOCH);

        new PointsChangedPublisher(kafka).on(event);

        verify(kafka).send("loyalty.points-changed", "cust-1", event);
    }
}
