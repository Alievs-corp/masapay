package az.masapay.demo;

import az.masapay.security.AuthenticatedUser;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * "Demonu sıfırla": resets a demo restaurant to its demo menu, tables and sample visits. The
 * service checks that the caller manages this restaurant and that it is a demo restaurant.
 */
@RestController
@RequestMapping("/api/admin/restaurants/{restaurantId}/demo")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','RESTO_MANAGER')")
@ConditionalOnProperty(prefix = "masapay.orders", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DemoResetController {

	private final DemoResetService demoResetService;

	public DemoResetController(DemoResetService demoResetService) {
		this.demoResetService = demoResetService;
	}

	@PostMapping("/reset")
	public DemoResetSummary reset(@PathVariable UUID restaurantId,
			@AuthenticationPrincipal AuthenticatedUser caller) {
		return demoResetService.reset(restaurantId, caller);
	}
}
