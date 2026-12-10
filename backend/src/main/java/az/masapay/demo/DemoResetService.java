package az.masapay.demo;

import az.masapay.domain.MenuCategory;
import az.masapay.domain.MenuItem;
import az.masapay.domain.Order;
import az.masapay.domain.OrderItem;
import az.masapay.domain.Restaurant;
import az.masapay.domain.RestaurantTable;
import az.masapay.domain.Transaction;
import az.masapay.domain.User;
import az.masapay.domain.enums.Allergen;
import az.masapay.domain.enums.OrderStatus;
import az.masapay.domain.enums.ReservationSource;
import az.masapay.domain.enums.ReservationStatus;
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
import az.masapay.reservation.ReservationItem;
import az.masapay.reservation.ReservationMath;
import az.masapay.reservation.ReservationRepository;
import az.masapay.reservation.ReservationRules;
import az.masapay.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * One-button reset of a demo restaurant ({@code is_demo}, set by the super admin). In one
 * transaction it deletes the restaurant's feedback, payments, reservations and bills, replaces its
 * menu with the demo menu, makes sure the demo tables M1-M6 and cabins K1-K5 exist (an existing
 * table keeps its id and QR token, so printed codes and shared links keep working; other tables
 * are left alone), switches the reservation rules to the demo rules and adds a few sample
 * reservations and feedback. Sample payments are marked {@link #DEMO_PAYMENT_METHOD} and never go
 * to a payment provider. Staff accounts are never touched.
 */
@Service
@ConditionalOnProperty(prefix = "masapay.orders", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DemoResetService {

	/** 409 reason for a restaurant that is not a demo restaurant. */
	public static final String NOT_A_DEMO_RESTAURANT = "NOT_A_DEMO_RESTAURANT";
	/** payment_method of the sample payments: nothing was charged. */
	public static final String DEMO_PAYMENT_METHOD = "DEMO";

	static final ZoneId ZONE = ZoneId.of("Asia/Baku");
	private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	private static final int CODE_LENGTH = 10;

	private final RestaurantRepository restaurantRepository;
	private final UserRepository userRepository;
	private final RestaurantTableRepository tableRepository;
	private final MenuCategoryRepository categoryRepository;
	private final MenuItemRepository itemRepository;
	private final OrderRepository orderRepository;
	private final OrderItemRepository orderItemRepository;
	private final TransactionRepository transactionRepository;
	private final ReservationRepository reservationRepository;
	private final ServiceFeedbackRepository feedbackRepository;
	private final DemoDataWiper wiper;
	private final ObjectProvider<ReservationRealtimeBroadcaster> broadcaster;
	private final Clock clock;
	private final SecureRandom random = new SecureRandom();

	@Autowired
	public DemoResetService(RestaurantRepository restaurantRepository, UserRepository userRepository,
			RestaurantTableRepository tableRepository, MenuCategoryRepository categoryRepository,
			MenuItemRepository itemRepository, OrderRepository orderRepository,
			OrderItemRepository orderItemRepository, TransactionRepository transactionRepository,
			ReservationRepository reservationRepository, ServiceFeedbackRepository feedbackRepository,
			DemoDataWiper wiper, ObjectProvider<ReservationRealtimeBroadcaster> broadcaster) {
		this(restaurantRepository, userRepository, tableRepository, categoryRepository, itemRepository,
			orderRepository, orderItemRepository, transactionRepository, reservationRepository, feedbackRepository,
			wiper, broadcaster, Clock.systemUTC());
	}

	DemoResetService(RestaurantRepository restaurantRepository, UserRepository userRepository,
			RestaurantTableRepository tableRepository, MenuCategoryRepository categoryRepository,
			MenuItemRepository itemRepository, OrderRepository orderRepository,
			OrderItemRepository orderItemRepository, TransactionRepository transactionRepository,
			ReservationRepository reservationRepository, ServiceFeedbackRepository feedbackRepository,
			DemoDataWiper wiper, ObjectProvider<ReservationRealtimeBroadcaster> broadcaster, Clock clock) {
		this.restaurantRepository = restaurantRepository;
		this.userRepository = userRepository;
		this.tableRepository = tableRepository;
		this.categoryRepository = categoryRepository;
		this.itemRepository = itemRepository;
		this.orderRepository = orderRepository;
		this.orderItemRepository = orderItemRepository;
		this.transactionRepository = transactionRepository;
		this.reservationRepository = reservationRepository;
		this.feedbackRepository = feedbackRepository;
		this.wiper = wiper;
		this.broadcaster = broadcaster;
		this.clock = clock;
	}

	@Transactional
	public DemoResetSummary reset(UUID restaurantId, AuthenticatedUser caller) {
		wiper.lockRestaurant(restaurantId);
		Restaurant restaurant = restaurantRepository.findById(restaurantId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
		checkAccess(caller, restaurantId);
		if (!restaurant.isDemo()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, NOT_A_DEMO_RESTAURANT);
		}

		wiper.deleteVisits(restaurantId);
		wiper.deleteMenu(restaurantId);

		Map<String, MenuItem> menu = createMenu(restaurant);
		Map<String, RestaurantTable> tables = ensureTables(restaurant);
		applyRules(restaurant);
		restaurantRepository.save(restaurant);

		List<Reservation> reservations = createReservations(restaurant, tables, menu);
		int feedback = createFeedback(restaurant, tables, menu);

		for (Reservation reservation : reservations) {
			String localDate = reservation.getStartsAt().atZone(ZONE).toLocalDate().toString();
			broadcaster.ifAvailable(b -> b.broadcastReservationChanged(restaurantId, reservation.getId(), localDate));
		}
		return new DemoResetSummary(menu.size(), tables.size(), reservations.size(), feedback);
	}

	/** SUPER_ADMIN may reset any demo restaurant; a RESTO_MANAGER only the one they belong to. */
	private void checkAccess(AuthenticatedUser caller, UUID restaurantId) {
		if (caller.role() == UserRole.SUPER_ADMIN) {
			return;
		}
		if (caller.role() == UserRole.RESTO_MANAGER) {
			UUID own = userRepository.findById(caller.id())
				.map(User::getRestaurant)
				.map(Restaurant::getId)
				.orElse(null);
			if (restaurantId.equals(own)) {
				return;
			}
		}
		throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No access to this restaurant");
	}

	// --- menu -------------------------------------------------------------------------------

	private Map<String, MenuItem> createMenu(Restaurant restaurant) {
		Map<String, MenuItem> byName = new HashMap<>();
		int sort = 0;
		for (DemoData.Category category : DemoData.MENU) {
			MenuCategory row = new MenuCategory();
			row.setRestaurant(restaurant);
			row.setName(category.name());
			row.setSortOrder(sort++);
			MenuCategory saved = categoryRepository.save(row);
			for (DemoData.Dish dish : category.dishes()) {
				MenuItem item = new MenuItem();
				item.setRestaurant(restaurant);
				item.setCategory(saved);
				item.setName(dish.name());
				item.setDescription(dish.description());
				item.setIngredients(dish.ingredients());
				item.setPrice(new BigDecimal(dish.price()));
				byName.put(dish.name(), itemRepository.save(item));
			}
		}
		return byName;
	}

	// --- tables -----------------------------------------------------------------------------

	/**
	 * Upserts the demo tables by label. An existing one keeps its id and QR token and only gets
	 * the demo place, seats and box; tables that are not part of the demo are left as they are,
	 * apart from being free again now that their bills are gone.
	 */
	private Map<String, RestaurantTable> ensureTables(Restaurant restaurant) {
		Map<String, RestaurantTable> existing = new HashMap<>();
		for (RestaurantTable table : tableRepository.findByRestaurantId(restaurant.getId())) {
			table.setStatus(TableStatus.AVAILABLE);
			existing.putIfAbsent(table.getLabel().toUpperCase(Locale.ROOT), table);
		}
		Map<String, RestaurantTable> demo = new HashMap<>();
		for (DemoData.Place place : DemoData.TABLES) {
			RestaurantTable table = existing.get(place.label().toUpperCase(Locale.ROOT));
			if (table == null) {
				table = new RestaurantTable();
				table.setRestaurant(restaurant);
				table.setLabel(place.label());
			}
			table.setKind(place.cabin() ? TableKind.CABIN : TableKind.TABLE);
			table.setFloor(place.floor());
			table.setZone(place.zone());
			table.setLocationDescription(place.location());
			table.setSeats(place.seats());
			table.setLayoutX(BigDecimal.valueOf(place.x()));
			table.setLayoutY(BigDecimal.valueOf(place.y()));
			table.setLayoutW(BigDecimal.valueOf(place.w()));
			table.setLayoutH(BigDecimal.valueOf(place.h()));
			table.setStatus(TableStatus.AVAILABLE);
			demo.put(place.label(), tableRepository.save(table));
		}
		return demo;
	}

	private static void applyRules(Restaurant restaurant) {
		ReservationRules rules = restaurant.getReservationRules();
		rules.setEnabled(true);
		rules.setBookingWindowDays(1);
		rules.setHoldMinutes(30);
		rules.setDefaultDurationMinutes(120);
		rules.setDepositType(DepositType.NONE);
		rules.setDepositValue(BigDecimal.ZERO);
		rules.setFreeCancelHours(2);
		rules.setLateCancelRefundPercent(BigDecimal.valueOf(50));
		rules.setNoShowRefundPercent(BigDecimal.ZERO);
	}

	// --- sample reservations ----------------------------------------------------------------

	/**
	 * Three bookings at the next full hours (Baku), each with a pre-order: one prepaid with a demo
	 * payment, one unpaid, and one (unpaid) with a child seat and a nut allergy.
	 */
	private List<Reservation> createReservations(Restaurant restaurant, Map<String, RestaurantTable> tables,
			Map<String, MenuItem> menu) {
		ZonedDateTime nextHour = ZonedDateTime.now(clock.withZone(ZONE)).truncatedTo(ChronoUnit.HOURS).plusHours(1);
		List<Reservation> created = new ArrayList<>();

		Reservation paid = reservation(restaurant, tables.get("M1"), "Aysel Məmmədova", "+994501112233", 2,
			nextHour.toInstant());
		addItem(paid, menu.get("Çoban salatı"), 2);
		addItem(paid, menu.get("Limonad"), 2);
		ReservationMath.recompute(paid);
		reservationRepository.save(paid);
		Transaction prepayment = demoPayment(restaurant, null, paid, paid.getItemsTotal(), BigDecimal.ZERO,
			SplitType.RESERVATION);
		paid.setPaidAmount(prepayment.getAmount());
		ReservationMath.recompute(paid);
		created.add(reservationRepository.save(paid));

		Reservation unpaid = reservation(restaurant, tables.get("M3"), "Rəşad Əliyev", "+994552223344", 3,
			nextHour.plusHours(1).toInstant());
		unpaid.setNote("Pəncərəyə yaxın olsa yaxşıdır.");
		// Without a pre-order or deposit nothing would be due and the booking would count as paid.
		addItem(unpaid, menu.get("Toyuq şişlik"), 3);
		addItem(unpaid, menu.get("Çay (dəm)"), 3);
		ReservationMath.recompute(unpaid);
		created.add(reservationRepository.save(unpaid));

		Reservation family = reservation(restaurant, tables.get("K5"), "Nigar Həsənova", "+994703334455", 5,
			nextHour.plusHours(2).toInstant());
		family.setChildSeats(1);
		family.setAllergies(new ArrayList<>(List.of(Allergen.NUTS)));
		family.setAllergyNote("Uşaqda qoz allergiyası var.");
		addItem(family, menu.get("Şah plov"), 1);
		addItem(family, menu.get("Paxlava"), 2);
		addItem(family, menu.get("Ayran"), 3);
		ReservationMath.recompute(family);
		created.add(reservationRepository.save(family));
		return created;
	}

	private Reservation reservation(Restaurant restaurant, RestaurantTable table, String guest, String phone,
			int partySize, Instant startsAt) {
		ReservationRules rules = restaurant.getReservationRules();
		Reservation reservation = new Reservation();
		reservation.setRestaurant(restaurant);
		reservation.setTable(table);
		reservation.setCode(newCode());
		reservation.setGuestName(guest);
		reservation.setGuestPhone(phone);
		reservation.setPartySize(partySize);
		reservation.setStartsAt(startsAt);
		reservation.setEndsAt(startsAt.plus(Duration.ofMinutes(rules.getDefaultDurationMinutes())));
		reservation.setStatus(ReservationStatus.CONFIRMED);
		reservation.setSource(ReservationSource.CUSTOMER);
		reservation.setCurrency(restaurant.getCurrency());
		reservation.setHoldMinutes(rules.getHoldMinutes());
		reservation.setFreeCancelUntil(startsAt.minus(Duration.ofHours(rules.getFreeCancelHours())));
		reservation.setLateCancelRefundPercent(rules.getLateCancelRefundPercent());
		reservation.setNoShowRefundPercent(rules.getNoShowRefundPercent());
		reservation.setDepositType(rules.getDepositType());
		reservation.setDepositValue(ReservationMath.money(rules.getDepositValue()));
		return reservation;
	}

	private static void addItem(Reservation reservation, MenuItem dish, int quantity) {
		ReservationItem item = new ReservationItem();
		item.setReservation(reservation);
		item.setMenuItem(dish);
		item.setName(dish.getName());
		item.setQuantity(quantity);
		item.setUnitPrice(ReservationMath.money(dish.getPrice()));
		item.setTotalPrice(ReservationMath.money(dish.getPrice().multiply(BigDecimal.valueOf(quantity))));
		reservation.getItems().add(item);
	}

	private String newCode() {
		for (int attempt = 0; attempt < 20; attempt++) {
			StringBuilder code = new StringBuilder(CODE_LENGTH);
			for (int i = 0; i < CODE_LENGTH; i++) {
				code.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
			}
			if (!reservationRepository.existsByCode(code.toString())) {
				return code.toString();
			}
		}
		throw new IllegalStateException("Could not find a free reservation code");
	}

	// --- sample paid bills with feedback ----------------------------------------------------

	/** Two paid table bills from earlier today, rated 9/10 and 5/10 (with a note). */
	private int createFeedback(Restaurant restaurant, Map<String, RestaurantTable> tables,
			Map<String, MenuItem> menu) {
		Instant now = clock.instant();
		feedback(restaurant, tables.get("M2"), now.minus(Duration.ofHours(3)), new BigDecimal("2.00"), 9,
			"Xidmət çox yaxşı idi, kabab ləzzətli idi.",
			Map.of(menu.get("Lülə kabab"), 1, menu.get("Ayran"), 2));
		feedback(restaurant, tables.get("M4"), now.minus(Duration.ofHours(2)), BigDecimal.ZERO, 5,
			"Yemək gec gəldi, plov bir az soyumuşdu.",
			Map.of(menu.get("Şah plov"), 1, menu.get("Çay (dəm)"), 1));
		return 2;
	}

	private void feedback(Restaurant restaurant, RestaurantTable table, Instant openedAt, BigDecimal tip, int score,
			String note, Map<MenuItem, Integer> lines) {
		Order order = new Order();
		order.setRestaurant(restaurant);
		order.setTable(table);
		order.setCurrency(restaurant.getCurrency());
		order.setStatus(OrderStatus.PAID);
		order.setOpenedAt(openedAt);
		order.setClosedAt(openedAt.plus(Duration.ofMinutes(50)));
		BigDecimal total = lines.entrySet().stream()
			.map(e -> e.getKey().getPrice().multiply(BigDecimal.valueOf(e.getValue())))
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		order.setTotalAmount(ReservationMath.money(total));
		Order savedOrder = orderRepository.save(order);

		Transaction payment = demoPayment(restaurant, savedOrder, null, savedOrder.getTotalAmount(), tip,
			SplitType.FULL);
		payment.setPaidAt(savedOrder.getClosedAt());

		lines.entrySet().stream()
			.sorted(Map.Entry.comparingByKey((a, b) -> a.getName().compareTo(b.getName())))
			.forEach(e -> {
				OrderItem item = new OrderItem();
				item.setOrder(savedOrder);
				item.setMenuItem(e.getKey());
				item.setName(e.getKey().getName());
				item.setQuantity(BigDecimal.valueOf(e.getValue()));
				item.setUnitPrice(ReservationMath.money(e.getKey().getPrice()));
				item.setTotalPrice(
					ReservationMath.money(e.getKey().getPrice().multiply(BigDecimal.valueOf(e.getValue()))));
				item.setPaid(true);
				item.setPaidTransaction(payment);
				orderItemRepository.save(item);
			});

		ServiceFeedback feedback = new ServiceFeedback();
		feedback.setRestaurant(restaurant);
		feedback.setTable(table);
		feedback.setOrder(savedOrder);
		feedback.setTransaction(payment);
		feedback.setScore((short) score);
		feedback.setNote(note);
		feedback.setAmountPaid(payment.getTotalAmount());
		feedback.setCurrency(payment.getCurrency());
		feedbackRepository.save(feedback);
	}

	/** A successful sample payment that was never sent to a payment provider. */
	private Transaction demoPayment(Restaurant restaurant, Order order, Reservation reservation, BigDecimal amount,
			BigDecimal tip, SplitType splitType) {
		Transaction transaction = new Transaction();
		transaction.setRestaurant(restaurant);
		transaction.setOrder(order);
		transaction.setReservation(reservation);
		transaction.setAmount(ReservationMath.money(amount));
		transaction.setTipAmount(ReservationMath.money(tip));
		transaction.setTotalAmount(ReservationMath.money(amount.add(tip)));
		transaction.setCurrency(restaurant.getCurrency());
		transaction.setStatus(TransactionStatus.SUCCESS);
		transaction.setSplitType(splitType);
		transaction.setPaymentMethod(DEMO_PAYMENT_METHOD);
		transaction.setPaidAt(clock.instant());
		return transactionRepository.save(transaction);
	}
}
