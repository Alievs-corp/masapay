package az.masapay.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import az.masapay.domain.MenuCategory;
import az.masapay.domain.MenuItem;
import az.masapay.domain.Order;
import az.masapay.domain.OrderItem;
import az.masapay.domain.Restaurant;
import az.masapay.domain.RestaurantTable;
import az.masapay.domain.Transaction;
import az.masapay.domain.User;
import az.masapay.domain.enums.Allergen;
import az.masapay.domain.enums.ReservationPaymentStatus;
import az.masapay.domain.enums.SplitType;
import az.masapay.domain.enums.TableKind;
import az.masapay.domain.enums.TableStatus;
import az.masapay.domain.enums.TransactionStatus;
import az.masapay.domain.enums.UserRole;
import az.masapay.feedback.ServiceFeedback;
import az.masapay.feedback.ServiceFeedbackRepository;
import az.masapay.realtime.ReservationRealtimeBroadcaster;
import az.masapay.repository.MenuCategoryRepository;
import az.masapay.repository.MenuItemRepository;
import az.masapay.repository.OrderItemRepository;
import az.masapay.repository.OrderRepository;
import az.masapay.repository.RestaurantRepository;
import az.masapay.repository.RestaurantTableRepository;
import az.masapay.repository.TransactionRepository;
import az.masapay.repository.UserRepository;
import az.masapay.reservation.DepositType;
import az.masapay.reservation.Reservation;
import az.masapay.reservation.ReservationRepository;
import az.masapay.reservation.ReservationRules;
import az.masapay.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class DemoResetServiceTest {

	private final RestaurantRepository restaurantRepository = mock(RestaurantRepository.class);
	private final UserRepository userRepository = mock(UserRepository.class);
	private final RestaurantTableRepository tableRepository = mock(RestaurantTableRepository.class);
	private final MenuCategoryRepository categoryRepository = mock(MenuCategoryRepository.class);
	private final MenuItemRepository itemRepository = mock(MenuItemRepository.class);
	private final OrderRepository orderRepository = mock(OrderRepository.class);
	private final OrderItemRepository orderItemRepository = mock(OrderItemRepository.class);
	private final TransactionRepository transactionRepository = mock(TransactionRepository.class);
	private final ReservationRepository reservationRepository = mock(ReservationRepository.class);
	private final ServiceFeedbackRepository feedbackRepository = mock(ServiceFeedbackRepository.class);
	private final DemoDataWiper wiper = mock(DemoDataWiper.class);
	@SuppressWarnings("unchecked")
	private final ObjectProvider<ReservationRealtimeBroadcaster> broadcasterProvider = mock(ObjectProvider.class);

	/** 2026-11-29 10:20 in Baku. */
	private final DemoResetService service = new DemoResetService(restaurantRepository, userRepository,
			tableRepository, categoryRepository, itemRepository, orderRepository, orderItemRepository,
			transactionRepository, reservationRepository, feedbackRepository, wiper, broadcasterProvider,
			Clock.fixed(Instant.parse("2026-11-29T06:20:00Z"), ZoneOffset.UTC));

	private final Restaurant demo = restaurant("Demo Restoran", true);
	private final Restaurant other = restaurant("Dolma", false);
	private final List<RestaurantTable> tables = new ArrayList<>();
	private final List<Reservation> reservations = new ArrayList<>();
	private final List<Transaction> transactions = new ArrayList<>();
	private final List<ServiceFeedback> feedback = new ArrayList<>();
	private final List<MenuItem> dishes = new ArrayList<>();

	private final AuthenticatedUser superAdmin =
			new AuthenticatedUser(UUID.randomUUID(), "admin@masapay.az", UserRole.SUPER_ADMIN);
	private final AuthenticatedUser demoManager = staff(UserRole.RESTO_MANAGER, demo);
	private final AuthenticatedUser otherManager = staff(UserRole.RESTO_MANAGER, other);
	private final AuthenticatedUser demoWaiter = staff(UserRole.WAITER, demo);

	private static Restaurant restaurant(String name, boolean isDemo) {
		Restaurant restaurant = new Restaurant();
		restaurant.setId(UUID.randomUUID());
		restaurant.setName(name);
		restaurant.setDemo(isDemo);
		return restaurant;
	}

	private AuthenticatedUser staff(UserRole role, Restaurant restaurant) {
		User user = new User();
		user.setId(UUID.randomUUID());
		user.setRole(role);
		user.setRestaurant(restaurant);
		when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
		return new AuthenticatedUser(user.getId(), role.name().toLowerCase() + "@demo.az", role);
	}

	private static <T> T withId(T entity, Function<T, UUID> id, java.util.function.Consumer<UUID> set) {
		if (id.apply(entity) == null) {
			set.accept(UUID.randomUUID());
		}
		return entity;
	}

	@BeforeEach
	void setUp() {
		when(restaurantRepository.findById(demo.getId())).thenReturn(Optional.of(demo));
		when(restaurantRepository.findById(other.getId())).thenReturn(Optional.of(other));
		when(restaurantRepository.save(any(Restaurant.class))).thenAnswer(inv -> inv.getArgument(0));
		when(tableRepository.findByRestaurantId(demo.getId())).thenAnswer(inv -> List.copyOf(tables));
		when(tableRepository.save(any(RestaurantTable.class))).thenAnswer(inv -> {
			RestaurantTable table = inv.getArgument(0);
			if (table.getId() == null) {
				table.setId(UUID.randomUUID());
				tables.add(table);
			}
			return table;
		});
		when(categoryRepository.save(any(MenuCategory.class))).thenAnswer(inv -> {
			MenuCategory category = inv.getArgument(0);
			return withId(category, MenuCategory::getId, category::setId);
		});
		when(itemRepository.save(any(MenuItem.class))).thenAnswer(inv -> {
			MenuItem item = inv.getArgument(0);
			dishes.add(item);
			return withId(item, MenuItem::getId, item::setId);
		});
		when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
			Order order = inv.getArgument(0);
			return withId(order, Order::getId, order::setId);
		});
		when(orderItemRepository.save(any(OrderItem.class))).thenAnswer(inv -> inv.getArgument(0));
		when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
			Transaction transaction = inv.getArgument(0);
			transactions.add(transaction);
			return withId(transaction, Transaction::getId, transaction::setId);
		});
		when(reservationRepository.existsByCode(anyString())).thenReturn(false);
		when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
			Reservation reservation = inv.getArgument(0);
			if (reservation.getId() == null) {
				reservation.setId(UUID.randomUUID());
				reservations.add(reservation);
			}
			return reservation;
		});
		when(feedbackRepository.save(any(ServiceFeedback.class))).thenAnswer(inv -> {
			feedback.add(inv.getArgument(0));
			return inv.getArgument(0);
		});
	}

	private void assertStatus(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, HttpStatus status,
			String reason) {
		assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class, e -> {
			assertThat(e.getStatusCode()).isEqualTo(status);
			if (reason != null) {
				assertThat(e.getReason()).isEqualTo(reason);
			}
		});
	}

	@Test
	void aWaiterOrAnotherRestaurantsManagerCannotReset() {
		assertStatus(() -> service.reset(demo.getId(), demoWaiter), HttpStatus.FORBIDDEN, null);
		assertStatus(() -> service.reset(demo.getId(), otherManager), HttpStatus.FORBIDDEN, null);
		verify(wiper, never()).deleteVisits(any());
		verify(wiper, never()).deleteMenu(any());
	}

	@Test
	void aRealRestaurantIsNeverReset() {
		assertStatus(() -> service.reset(other.getId(), otherManager), HttpStatus.CONFLICT,
				DemoResetService.NOT_A_DEMO_RESTAURANT);
		assertStatus(() -> service.reset(other.getId(), superAdmin), HttpStatus.CONFLICT,
				DemoResetService.NOT_A_DEMO_RESTAURANT);
		verify(wiper, never()).deleteVisits(any());
		verify(wiper, never()).deleteMenu(any());
	}

	@Test
	void anUnknownRestaurantIsNotFound() {
		when(restaurantRepository.findById(any())).thenReturn(Optional.empty());
		assertStatus(() -> service.reset(UUID.randomUUID(), superAdmin), HttpStatus.NOT_FOUND, null);
	}

	@Test
	void theManagerResetsOnlyTheirDemoRestaurant() {
		DemoResetSummary summary = service.reset(demo.getId(), demoManager);

		assertThat(summary).isEqualTo(new DemoResetSummary(11, 11, 3, 2));
		var order = inOrder(wiper, restaurantRepository);
		order.verify(wiper).lockRestaurant(demo.getId());
		order.verify(restaurantRepository).findById(demo.getId());
		verify(wiper).deleteVisits(demo.getId());
		verify(wiper).deleteMenu(demo.getId());
		verify(wiper, never()).deleteVisits(other.getId());
		verify(wiper, never()).deleteMenu(other.getId());
		verify(tableRepository, never()).findByRestaurantId(other.getId());
	}

	@Test
	void theSuperAdminCanResetToo() {
		assertThat(service.reset(demo.getId(), superAdmin).menuItems()).isEqualTo(11);
	}

	@Test
	void existingTablesKeepTheirIdsAndQrTokensAndExtraTablesStay() {
		RestaurantTable m1 = table("M1");
		m1.setStatus(TableStatus.OCCUPIED);
		RestaurantTable terrace = table("Terras 1");
		UUID m1Id = m1.getId();
		UUID m1Token = m1.getQrToken();

		service.reset(demo.getId(), demoManager);
		Map<String, RestaurantTable> afterFirst = byLabel();
		service.reset(demo.getId(), demoManager);
		Map<String, RestaurantTable> afterSecond = byLabel();

		assertThat(tables).hasSize(12);
		assertThat(afterSecond.get("M1").getId()).isEqualTo(m1Id);
		assertThat(afterSecond.get("M1").getQrToken()).isEqualTo(m1Token);
		assertThat(afterSecond.get("M1").getStatus()).isEqualTo(TableStatus.AVAILABLE);
		assertThat(afterSecond.get("M1").getSeats()).isEqualTo(2);
		for (String label : afterFirst.keySet()) {
			assertThat(afterSecond.get(label).getId()).isEqualTo(afterFirst.get(label).getId());
			assertThat(afterSecond.get(label).getQrToken()).isEqualTo(afterFirst.get(label).getQrToken());
		}
		assertThat(afterSecond.get("Terras 1")).isSameAs(terrace);
		assertThat(terrace.getSeats()).isEqualTo(4);
		RestaurantTable k5 = afterSecond.get("K5");
		assertThat(k5.getKind()).isEqualTo(TableKind.CABIN);
		assertThat(k5.getFloor()).isEqualTo(2);
		assertThat(k5.getLocationDescription()).contains("5-ci kabinet");
	}

	@Test
	void theDemoRulesSampleReservationsAndFeedbackAreCreated() {
		ReservationRules rules = demo.getReservationRules();
		rules.setEnabled(false);
		rules.setDepositType(DepositType.FIXED);
		rules.setDepositValue(BigDecimal.TEN);

		service.reset(demo.getId(), demoManager);

		assertThat(rules.isEnabled()).isTrue();
		assertThat(rules.getBookingWindowDays()).isEqualTo(1);
		assertThat(rules.getHoldMinutes()).isEqualTo(30);
		assertThat(rules.getDefaultDurationMinutes()).isEqualTo(120);
		assertThat(rules.getDepositType()).isEqualTo(DepositType.NONE);
		assertThat(rules.getFreeCancelHours()).isEqualTo(2);
		assertThat(rules.getLateCancelRefundPercent()).isEqualByComparingTo("50");
		assertThat(rules.getNoShowRefundPercent()).isEqualByComparingTo("0");

		assertThat(dishes).extracting(MenuItem::getName).contains("Şah plov", "Paxlava", "Çay (dəm)");
		assertThat(dishes).allSatisfy(dish -> assertThat(dish.getIngredients()).isNotBlank());

		assertThat(reservations).hasSize(3);
		assertThat(reservations).extracting(r -> r.getStartsAt().toString())
			.containsExactly("2026-11-29T07:00:00Z", "2026-11-29T08:00:00Z", "2026-11-29T09:00:00Z");
		Reservation paid = reservations.get(0);
		assertThat(paid.getPaymentStatus()).isEqualTo(ReservationPaymentStatus.PAID);
		assertThat(paid.getPaidAmount()).isEqualByComparingTo("21.00");
		assertThat(reservations.get(1).getPaymentStatus()).isEqualTo(ReservationPaymentStatus.UNPAID);
		Reservation family = reservations.get(2);
		assertThat(family.getPaymentStatus()).isEqualTo(ReservationPaymentStatus.UNPAID);
		assertThat(family.getChildSeats()).isEqualTo(1);
		assertThat(family.getAllergies()).containsExactly(Allergen.NUTS);
		assertThat(family.getItems()).extracting(i -> i.getName()).contains("Paxlava");
		assertThat(family.getPartySize()).isLessThanOrEqualTo(family.getTable().getSeats());

		assertThat(transactions).hasSize(3).allSatisfy(t -> {
			assertThat(t.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
			assertThat(t.getPaymentMethod()).isEqualTo(DemoResetService.DEMO_PAYMENT_METHOD);
			assertThat(t.getPayriffOrderId()).isNull();
			assertThat(t.getRestaurant()).isSameAs(demo);
		});
		assertThat(transactions.get(0).getSplitType()).isEqualTo(SplitType.RESERVATION);
		assertThat(transactions.get(0).getReservation()).isSameAs(paid);

		assertThat(feedback).extracting(f -> (int) f.getScore()).containsExactly(9, 5);
		assertThat(feedback.get(1).getNote()).isNotBlank();
		assertThat(feedback).allSatisfy(f -> {
			assertThat(f.getAmountPaid()).isEqualByComparingTo(f.getTransaction().getTotalAmount());
			assertThat(f.getTransaction().getOrder()).isNotNull();
		});
		verify(feedbackRepository, times(2)).save(any(ServiceFeedback.class));
	}

	private RestaurantTable table(String label) {
		RestaurantTable table = new RestaurantTable();
		table.setId(UUID.randomUUID());
		table.setRestaurant(demo);
		table.setLabel(label);
		tables.add(table);
		return table;
	}

	private Map<String, RestaurantTable> byLabel() {
		return tables.stream().collect(Collectors.toMap(RestaurantTable::getLabel, Function.identity()));
	}
}
