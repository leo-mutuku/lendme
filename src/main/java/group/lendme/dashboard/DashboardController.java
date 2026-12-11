// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.dashboard;

import group.lendme.dashboard.dto.AdminDashboard;
import group.lendme.dashboard.dto.BorrowerDashboard;
import group.lendme.dashboard.dto.LenderDashboard;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Overview page figures. Served at /api/v1. SecurityConfig requires borrower mode for
 * /dashboard/borrower, lender mode for /dashboard/lender, and ADMIN for /admin/**.
 * Single responsibility keeps HTTP handling here and dashboard calculations in the service.
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Dashboards", description = "Figures for the overview pages")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/dashboard/borrower")
    @Operation(summary = "Borrower overview")
    public BorrowerDashboard borrower(@AuthenticationPrincipal Jwt jwt) {
        return dashboardService.forBorrower(UUID.fromString(jwt.getSubject()));
    }

    @GetMapping("/dashboard/lender")
    @Operation(summary = "Lender overview")
    public LenderDashboard lender(@AuthenticationPrincipal Jwt jwt) {
        return dashboardService.forLender(UUID.fromString(jwt.getSubject()));
    }

    @GetMapping("/admin/dashboard")
    @Operation(summary = "Admin overview")
    public AdminDashboard admin() {
        return dashboardService.forAdmin();
    }
}
