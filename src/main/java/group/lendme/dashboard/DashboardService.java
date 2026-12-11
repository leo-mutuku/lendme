// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.dashboard;

import group.lendme.dashboard.dto.AdminDashboard;
import group.lendme.dashboard.dto.BorrowerDashboard;
import group.lendme.dashboard.dto.LenderDashboard;

import java.util.UUID;

/**
 * Figures for the three overview pages.
 * DashboardController depends on this interface; DashboardServiceImpl is the implementation.
 * Dependency inversion keeps the controller independent of repositories and query details.
 */
public interface DashboardService {

    BorrowerDashboard forBorrower(UUID userId);

    LenderDashboard forLender(UUID userId);

    AdminDashboard forAdmin();
}
