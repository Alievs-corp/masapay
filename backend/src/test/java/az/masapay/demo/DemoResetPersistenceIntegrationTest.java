package az.masapay.demo;

import static org.assertj.core.api.Assertions.assertThat;

import az.masapay.domain.enums.UserRole;
import az.masapay.security.AuthenticatedUser;
import az.masapay.security.SecretCipher;
import jakarta.persistence.EntityManager;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * The demo reset against a real PostgreSQL: the wipe passes every foreign key (combos, paid bill
 * lines, reservation payments, feedback), a second reset works, the demo tables keep their ids and
 * QR tokens, and another restaurant's data is untouched. Skipped when Docker is absent.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Import({ SecretCipher.class, DemoDataWiper.class, DemoResetService.class })
@TestPropertySource(properties = "masapay.security.allow-dev-secrets=true")
class DemoResetPersistenceIntegrationTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

	private static final String[] COUNTED = { "menu_categories", "menu_items", "menu_combo_components", "orders",
		"transactions", "reservations", "reservation_items", "service_feedback", "tables" };

	@Autowired
	private DemoResetService service;
	@Autowired
	private JdbcTemplate jdbc;
	@Autowired
	private EntityManager entityManager;

	private final AuthenticatedUser superAdmin =
			new AuthenticatedUser(UUID.randomUUID(), "admin@masapay.az", UserRole.SUPER_ADMIN);

	@Test
	void resetWipesOnlyTheDemoRestaurantAndKeepsItsTables() {
		UUID demo = restaurantWithVisits("Demo", true, "M1");
		UUID other = restaurantWithVisits("Dolma", false, "T1");
		Map<String, Object> m1Before = jdbc.queryForMap("SELECT id, qr_token FROM tables WHERE restaurant_id = ?",
			demo);
		Map<String, Long> otherBefore = counts(other);

		DemoResetSummary first = service.reset(demo, superAdmin);
		entityManager.flush();
		entityManager.clear();
		Map<String, Object> afterFirst = tokens(demo);
		DemoResetSummary second = service.reset(demo, superAdmin);
		entityManager.flush();
		entityManager.clear();

		assertThat(first).isEqualTo(new DemoResetSummary(11, 11, 3, 2));
		assertThat(second).isEqualTo(first);
		Map<String, Long> demoAfter = counts(demo);
		assertThat(demoAfter.get("menu_items")).isEqualTo(11);
		assertThat(demoAfter.get("menu_categories")).isEqualTo(4);
		assertThat(demoAfter.get("menu_combo_components")).isZero();
		assertThat(demoAfter.get("tables")).isEqualTo(11);
		assertThat(demoAfter.get("reservations")).isEqualTo(3);
		assertThat(demoAfter.get("service_feedback")).isEqualTo(2);
		assertThat(demoAfter.get("orders")).isEqualTo(2);
		assertThat(demoAfter.get("transactions")).isEqualTo(3);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM transactions WHERE restaurant_id = ? "
			+ "AND payment_method <> 'DEMO'", Long.class, demo)).isZero();

		Map<String, Object> m1After = jdbc.queryForMap(
			"SELECT id, qr_token FROM tables WHERE restaurant_id = ? AND label = 'M1'", demo);
		assertThat(m1After).isEqualTo(m1Before);
		assertThat(tokens(demo)).isEqualTo(afterFirst);
		assertThat(jdbc.queryForObject("SELECT resv_enabled FROM restaurants WHERE id = ?", Boolean.class, demo))
			.isTrue();

		assertThat(counts(other)).isEqualTo(otherBefore);
	}

	private Map<String, Object> tokens(UUID restaurantId) {
		Map<String, Object> tokens = new java.util.TreeMap<>();
		jdbc.queryForList("SELECT label, id, qr_token FROM tables WHERE restaurant_id = ?", restaurantId)
			.forEach(row -> tokens.put((String) row.get("label"), row.get("id") + "/" + row.get("qr_token")));
		return tokens;
	}

	private Map<String, Long> counts(UUID restaurantId) {
		Map<String, Long> counts = new java.util.TreeMap<>();
		for (String table : COUNTED) {
			String sql = switch (table) {
				case "menu_combo_components" -> "SELECT count(*) FROM menu_combo_components c "
					+ "JOIN menu_items i ON i.id = c.combo_id WHERE i.restaurant_id = ?";
				case "reservation_items" -> "SELECT count(*) FROM reservation_items ri "
					+ "JOIN reservations r ON r.id = ri.reservation_id WHERE r.restaurant_id = ?";
				default -> "SELECT count(*) FROM " + table + " WHERE restaurant_id = ?";
			};
			counts.put(table, jdbc.queryForObject(sql, Long.class, restaurantId));
		}
		return counts;
	}

	/** A restaurant with one table, a combo dish, a paid bill, a prepaid reservation and feedback. */
	private UUID restaurantWithVisits(String name, boolean isDemo, String tableLabel) {
		UUID restaurant = UUID.randomUUID();
		jdbc.update("INSERT INTO restaurants (id, name, is_demo, resv_enabled) VALUES (?, ?, ?, false)", restaurant,
			name, isDemo);
		UUID table = UUID.randomUUID();
		jdbc.update("INSERT INTO tables (id, restaurant_id, label) VALUES (?, ?, ?)", table, restaurant, tableLabel);
		UUID category = UUID.randomUUID();
		jdbc.update("INSERT INTO menu_categories (id, restaurant_id, name) VALUES (?, ?, 'Yeməklər')", category,
			restaurant);
		UUID dish = UUID.randomUUID();
		UUID combo = UUID.randomUUID();
		jdbc.update("INSERT INTO menu_items (id, restaurant_id, category_id, name, price) VALUES (?, ?, ?, 'Dolma', 9)",
			dish, restaurant, category);
		jdbc.update("INSERT INTO menu_items (id, restaurant_id, category_id, name, price) VALUES (?, ?, ?, 'Set', 12)",
			combo, restaurant, category);
		jdbc.update("INSERT INTO menu_combo_components (combo_id, component_id, quantity) VALUES (?, ?, 1)", combo,
			dish);
		jdbc.update("INSERT INTO menu_item_suggestions (item_id, suggested_id, sort_order) VALUES (?, ?, 0)", dish,
			combo);

		UUID order = UUID.randomUUID();
		jdbc.update("INSERT INTO orders (id, restaurant_id, table_id, status, total_amount) VALUES (?, ?, ?, 'PAID', 9)",
			order, restaurant, table);
		UUID payment = UUID.randomUUID();
		jdbc.update("INSERT INTO transactions (id, order_id, restaurant_id, amount, total_amount, status) "
			+ "VALUES (?, ?, ?, 9, 9, 'SUCCESS')", payment, order, restaurant);
		jdbc.update("INSERT INTO order_items (order_id, name, unit_price, total_price, menu_item_id, paid, "
			+ "paid_transaction_id) VALUES (?, 'Dolma', 9, 9, ?, true, ?)", order, dish, payment);
		jdbc.update("INSERT INTO service_feedback (restaurant_id, table_id, order_id, transaction_id, score, "
			+ "amount_paid) VALUES (?, ?, ?, ?, 8, 9)", restaurant, table, order, payment);

		UUID reservation = UUID.randomUUID();
		jdbc.update("INSERT INTO reservations (id, restaurant_id, table_id, code, guest_name, guest_phone, party_size, "
			+ "starts_at, ends_at, hold_minutes, free_cancel_until, late_cancel_refund_percent, "
			+ "no_show_refund_percent, order_id) VALUES (?, ?, ?, ?, 'Aysel', '+994501234567', 2, "
			+ "now() + interval '1 hour', now() + interval '3 hours', 30, now(), 0, 0, ?)", reservation, restaurant,
			table, name.toUpperCase().substring(0, 4) + "CODE01", order);
		jdbc.update("INSERT INTO reservation_items (reservation_id, menu_item_id, name, quantity, unit_price, "
			+ "total_price) VALUES (?, ?, 'Dolma', 1, 9, 9)", reservation, dish);
		UUID prepayment = UUID.randomUUID();
		jdbc.update("INSERT INTO transactions (id, reservation_id, restaurant_id, amount, total_amount, status, "
			+ "split_type) VALUES (?, ?, ?, 9, 9, 'SUCCESS', 'RESERVATION')", prepayment, reservation, restaurant);
		jdbc.update("INSERT INTO service_feedback (restaurant_id, table_id, reservation_id, transaction_id, score, "
			+ "note, amount_paid) VALUES (?, ?, ?, ?, 4, 'Gec gəldi', 9)", restaurant, table, reservation,
			prepayment);
		return restaurant;
	}
}
