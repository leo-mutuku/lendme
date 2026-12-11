package group.lendme.config;

import group.lendme.user.AccountType;
import group.lendme.user.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * Stateless API security: no sessions, no CSRF (no cookies), every request
 * carries "Authorization: Bearer <jwt>" except the public paths below.
 */
@Configuration
public class SecurityConfig {

    /** Listed one by one so any new endpoint requires a token unless added here. */
    public static final String[] PUBLIC_PATHS = {
            WebConfig.API_V1 + "/auth/register",
            WebConfig.API_V1 + "/auth/verify-email",
            WebConfig.API_V1 + "/auth/resend-verification",
            WebConfig.API_V1 + "/auth/login",
            WebConfig.API_V1 + "/auth/refresh",
            WebConfig.API_V1 + "/auth/logout",
            WebConfig.API_V1 + "/auth/forgot-password",
            WebConfig.API_V1 + "/auth/reset-password",
            "/error"
    };

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, UserRepository users) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(OpenApiConfig.SWAGGER_PATHS).permitAll()
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        .requestMatchers(WebConfig.API_V1 + "/admin/dashboard").hasRole("ADMIN")
                        .requestMatchers(WebConfig.API_V1 + "/dashboard/borrower")
                            .access((authentication, context) -> dashboardAccess(authentication.get(), users, AccountType.BORROWER))
                        .requestMatchers(WebConfig.API_V1 + "/dashboard/lender")
                            .access((authentication, context) -> dashboardAccess(authentication.get(), users, AccountType.LENDER))
                        .anyRequest().authenticated())
                .oauth2ResourceServer(rs -> rs.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    private AuthorizationDecision dashboardAccess(Authentication authentication, UserRepository users, AccountType type) {
        if (!(authentication instanceof JwtAuthenticationToken jwt) || jwt.getToken().getSubject() == null) {
            return new AuthorizationDecision(false);
        }
        UUID userId;
        try {
            userId = UUID.fromString(jwt.getToken().getSubject());
        } catch (IllegalArgumentException e) {
            return new AuthorizationDecision(false);
        }
        return new AuthorizationDecision(users.findById(userId)
                .filter(user -> user.isEnabled() && user.getAccountType() == type)
                .isPresent());
    }

    /** Maps the "roles" claim (e.g. ["USER","ADMIN"]) to ROLE_USER, ROLE_ADMIN. */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    /**
     * Lets the frontend (a different origin, e.g. http://localhost:5173) call the API
     * from the browser. Auth uses a Bearer header, not cookies, so credentials stay off.
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(SecurityProperties props) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(props.cors().allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(false);
        config.setMaxAge(Duration.ofHours(1)); // browsers cache the preflight answer

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration(WebConfig.API_V1 + "/**", config);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
