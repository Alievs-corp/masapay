package az.masapay.demo;

import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Deletes one restaurant's visits and menu with plain SQL, in the caller's transaction, in the
 * order the foreign keys need: feedback, payments (tips are part of them), reservations (their
 * pre-order lines cascade), bills (their lines cascade), then the menu. Tables, staff accounts and
 * the restaurant row itself are never touched, and every statement is limited to the restaurant.
 */
@Component
@ConditionalOnProperty(prefix = "masapay.orders", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataWiper {

	private static final String ITEMS_OF_RESTAURANT = "SELECT id FROM menu_items WHERE restaurant_id = ?";

	private final JdbcTemplate jdbc;

	public DemoDataWiper(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/** Row-locks the restaurant until the transaction ends, so two resets run one after the other. */
	public void lockRestaurant(UUID restaurantId) {
		jdbc.queryForList("SELECT id FROM restaurants WHERE id = ? FOR UPDATE", UUID.class, restaurantId);
	}

	/** Feedback, payments, reservations and bills of the restaurant. */
	public void deleteVisits(UUID restaurantId) {
		jdbc.update("DELETE FROM service_feedback WHERE restaurant_id = ?", restaurantId);
		jdbc.update("DELETE FROM transactions WHERE restaurant_id = ?", restaurantId);
		jdbc.update("DELETE FROM reservations WHERE restaurant_id = ?", restaurantId);
		jdbc.update("DELETE FROM orders WHERE restaurant_id = ?", restaurantId);
	}

	/** Categories and dishes, with their combos, suggestions and photos. */
	public void deleteMenu(UUID restaurantId) {
		// RESTRICT on the component side: remove the combo rows before the dishes.
		jdbc.update("DELETE FROM menu_combo_components WHERE combo_id IN (" + ITEMS_OF_RESTAURANT
			+ ") OR component_id IN (" + ITEMS_OF_RESTAURANT + ")", restaurantId, restaurantId);
		jdbc.update("DELETE FROM menu_items WHERE restaurant_id = ?", restaurantId);
		jdbc.update("DELETE FROM menu_categories WHERE restaurant_id = ?", restaurantId);
	}
}
