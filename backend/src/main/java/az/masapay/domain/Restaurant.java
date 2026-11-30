package az.masapay.domain;

import az.masapay.domain.enums.PosType;
import az.masapay.reservation.ReservationRules;
import jakarta.persistence.Embedded;
import az.masapay.domain.enums.SubscriptionPlan;
import az.masapay.domain.enums.SubscriptionStatus;
import az.masapay.security.EncryptedStringConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "restaurants")
@Getter
@Setter
@NoArgsConstructor
public class Restaurant extends BaseEntity {

	@Column(nullable = false)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "pos_type", nullable = false, length = 20)
	private PosType posType = PosType.CUSTOM;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(nullable = false, length = 3)
	private String currency = "AZN";

	/** A super admin switches a restaurant off (#147): its customers can then neither order nor pay. */
	@Column(nullable = false)
	private boolean active = true;

	/**
	 * A demo restaurant (V35), switched on only by a super admin. Its manager may reset its
	 * operational data and menu back to the demo set; real restaurants can never be reset.
	 */
	@Column(name = "is_demo", nullable = false)
	private boolean demo;

	/** iiko API login; stored encrypted (#157), never returned to clients in clear text. */
	@Convert(converter = EncryptedStringConverter.class)
	@Column(name = "iiko_api_login", length = 1024)
	private String iikoApiLogin;

	@Column(name = "iiko_organization_id")
	private UUID iikoOrganizationId;

	@Column(name = "iiko_payment_type_id")
	private UUID iikoPaymentTypeId;

	@Column(name = "payriff_merchant_id", length = 128)
	private String payriffMerchantId;

	/** Payriff secret key; stored encrypted (#157), never returned to clients in clear text. */
	@Convert(converter = EncryptedStringConverter.class)
	@Column(name = "payriff_secret_key", length = 1024)
	private String payriffSecretKey;

	/** Service charge in percent of the items, e.g. 10.00; null when the restaurant charges none. */
	@Column(name = "service_charge_percent", precision = 5, scale = 2)
	private BigDecimal serviceChargePercent;

	/** The current subscription (#148); null plan when none was ever set. */
	@Enumerated(EnumType.STRING)
	@Column(name = "subscription_plan", length = 20)
	private SubscriptionPlan subscriptionPlan;

	@Column(name = "subscription_trial", nullable = false)
	private boolean subscriptionTrial;

	/** First and last day of the subscription, both included, in Baku time. */
	@Column(name = "subscription_starts_on")
	private LocalDate subscriptionStartsOn;

	@Column(name = "subscription_ends_on")
	private LocalDate subscriptionEndsOn;

	/** What the restaurant pays the platform per month, in its currency. */
	@Column(name = "subscription_monthly_fee", precision = 10, scale = 2)
	private BigDecimal subscriptionMonthlyFee;

	/** Reservation rules (booking window, hold, deposit, refunds), edited in the admin settings. */
	@Embedded
	private ReservationRules reservationRules = new ReservationRules();

	/** The rules, never null. */
	public ReservationRules getReservationRules() {
		if (reservationRules == null) {
			reservationRules = new ReservationRules();
		}
		return reservationRules;
	}

	/** Where the subscription stands on {@code today}: after its last day it has expired. */
	public SubscriptionStatus subscriptionStatusOn(LocalDate today) {
		if (subscriptionPlan == null) {
			return SubscriptionStatus.NONE;
		}
		if (today.isAfter(subscriptionEndsOn)) {
			return SubscriptionStatus.EXPIRED;
		}
		return subscriptionTrial ? SubscriptionStatus.TRIAL : SubscriptionStatus.ACTIVE;
	}
}
