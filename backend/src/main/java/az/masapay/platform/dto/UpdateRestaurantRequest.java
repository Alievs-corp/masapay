package az.masapay.platform.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

/**
 * Rename a restaurant, switch it on / off (#147) or mark it as a demo restaurant; null fields stay
 * as they are.
 */
public record UpdateRestaurantRequest(@Size(min = 1, max = 255) String name, Boolean active,
		@JsonProperty("isDemo") Boolean demo) {
}
