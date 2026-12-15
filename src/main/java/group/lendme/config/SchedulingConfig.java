package group.lendme.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled methods (e.g. LoanStatusJob). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
