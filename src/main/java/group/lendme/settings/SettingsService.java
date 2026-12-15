// LendMe integration authored by Wilson Mutua.
package group.lendme.settings;

import group.lendme.settings.dto.PlatformSettings;

/**
 * The platform's current rules. SettingsController depends on this interface;
 * SettingsServiceImpl is the implementation.
 */
public interface SettingsService {

    PlatformSettings current();
}
