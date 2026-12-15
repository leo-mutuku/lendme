// LendMe integration authored by Wilson Mutua.
package group.lendme.settings;

import group.lendme.settings.dto.PlatformSettings;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Served at /api/v1/admin/settings. /admin/** needs the ADMIN role (SecurityConfig). */
@RestController
@RequiredArgsConstructor
@Tag(name = "Admin: settings", description = "The platform's current rules (read-only)")
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping("/admin/settings")
    @Operation(summary = "Current platform settings", description = "Read-only; set in configuration. No secrets.")
    public PlatformSettings current() {
        return settingsService.current();
    }
}
