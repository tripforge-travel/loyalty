package travel.tripforge.loyalty.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import travel.tripforge.loyalty.account.LoyaltyService;

/** Earns points on {@code booking.confirmed}; takes them back on {@code booking.cancelled}. */
@Component
public class BookingEventsListener {

    private static final Logger log = LoggerFactory.getLogger(BookingEventsListener.class);

    private final ObjectMapper mapper;
    private final LoyaltyService loyalty;

    public BookingEventsListener(ObjectMapper mapper, LoyaltyService loyalty) {
        this.mapper = mapper;
        this.loyalty = loyalty;
    }

    @KafkaListener(topics = "booking.confirmed")
    public void onConfirmed(String payload) throws JsonProcessingException {
        BookingEvent event = mapper.readValue(payload, BookingEvent.class);
        if (event.bookingId() == null || event.customerId() == null) {
            log.warn("Ignoring booking.confirmed without bookingId/customerId: {}", payload);
            return;
        }
        long points = loyalty.pointsFor(event.totalAmount());
        if (points <= 0) {
            log.info("Booking {} earns no points (total {})", event.bookingId(), event.totalAmount());
            return;
        }
        loyalty.earn(event.customerId(), points, event.bookingId(), LoyaltyService.earnReference(event.bookingId()),
                "Booking " + event.bookingId());
    }

    @KafkaListener(topics = "booking.cancelled")
    public void onCancelled(String payload) throws JsonProcessingException {
        BookingEvent event = mapper.readValue(payload, BookingEvent.class);
        if (event.bookingId() == null) {
            log.warn("Ignoring booking.cancelled without bookingId: {}", payload);
            return;
        }
        loyalty.reverseBooking(event.bookingId());
    }
}
