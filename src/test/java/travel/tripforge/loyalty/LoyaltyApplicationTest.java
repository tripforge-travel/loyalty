package travel.tripforge.loyalty;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/** The whole context on H2 (Flyway applies the real migrations); Kafka listeners do not start. */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:loyalty;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.kafka.listener.auto-startup=false"
})
class LoyaltyApplicationTest {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void contextLoadsAndMigrates() {
        assertThat(jdbc.queryForObject("select count(*) from loyalty_account", Long.class)).isZero();
    }
}
