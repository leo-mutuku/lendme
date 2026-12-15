package group.lendme.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import group.lendme.auth.TokenService;
import group.lendme.user.AccountType;
import group.lendme.user.UserRepository;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Stateless API security: no sessions, no CSRF (no cookies), every request
 * carries "Authorization: Bearer <jwt>" except the public paths below.
 *
 * Access is decided by authorities taken from the token:
 *   ROLE_USER / ROLE_ADMIN       from the "roles" claim (platform permissions)
 *   MODE_BORROWER / MODE_LENDER  from the "mode" claim (what this session acts as)
 */
@Configuration
public class SecurityConfig {

    private static final String API = WebConfig.API_V1;
    private static final String LENDER = AccountType.LENDER.authority();
    private static final String BORROWER = AccountType.BORROWER.authority();

    /** Listed one by one so any new endpoint requires a token unless added here. */
    public static final String[] PUBLIC_PATHS = {
            WebConfig.API_V1 + "/auth/register",
            WebConfig.API_V1 + "/auth/verify-email",
            WebConfig.API_V1 + "/auth/resend-verification",
            WebConfig.API_V1 + "/auth/login",
            WebConfig.API_V1 + "/auth/login/verify",
            WebConfig.API_V1 + "/auth/refresh",
            WebConfig.API_V1 + "/auth/logout",
            WebConfig.API_V1 + "/auth/forgot-password",
            WebConfig.API_V1 + "/auth/reset-password",
            "/error"
    };

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JsonAccessDeniedHandler accessDenied,
                                            UserRepository users) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(OpenApiConfig.SWAGGER_PATHS).permitAll()
                            .requestMatchers(PUBLIC_PATHS).permitAll()
                            .requestMatchers(API + "/admin/**").hasRole("ADMIN")
                            .requestMatchers(API + "/dashboard/borrower")
                                .access((authentication, context) -> memberMode(authentication.get(), users, AccountType.BORROWER))
                            .requestMatchers(API + "/dashboard/lender", API + "/lender/members")
                                .access((authentication, context) -> memberMode(authentication.get(), users, AccountType.LENDER));
                    lenderModeRules(auth);
                    borrowerModeRules(auth);
                    auth.anyRequest().authenticated(); // e.g. /loans/mine, /users/me, /auth/mode
                })
                .oauth2ResourceServer(rs -> rs
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .accessDeniedHandler(accessDenied))
                .build();
    }

    private AuthorizationDecision memberMode(Authentication authentication, UserRepository users, AccountType mode) {
        if (!(authentication instanceof JwtAuthenticationToken jwt) || jwt.getToken().getSubject() == null
                || jwt.getAuthorities().stream().noneMatch(authority -> mode.authority().equals(authority.getAuthority()))) {
            return new AuthorizationDecision(false);
        }
        try {
            UUID id = UUID.fromString(jwt.getToken().getSubject());
            return new AuthorizationDecision(users.findById(id)
                    .filter(user -> user.isEnabled() && user.has(mode))
                    .isPresent());
        } catch (IllegalArgumentException e) {
            return new AuthorizationDecision(false);
        }
    }

    /** Publishing offers and deciding on applications: lender mode. */
    private static void lenderModeRules(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        auth.requestMatchers(HttpMethod.POST, API + "/offers",
                        API + "/offers/*/pause", API + "/offers/*/resume", API + "/offers/*/close").hasAuthority(LENDER)
                .requestMatchers(HttpMethod.PUT, API + "/offers/*").hasAuthority(LENDER)
                .requestMatchers(API + "/offers/mine", API + "/applications/received").hasAuthority(LENDER)
                .requestMatchers(HttpMethod.POST, API + "/applications/*/review",
                        API + "/applications/*/approve", API + "/applications/*/reject").hasAuthority(LENDER);
    }

    /** Browsing offers, applying and repaying: borrower mode. */
    private static void borrowerModeRules(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        auth.requestMatchers(HttpMethod.GET, API + "/offers", API + "/applications/mine").hasAuthority(BORROWER)
                .requestMatchers(HttpMethod.POST, API + "/applications",
                        API + "/applications/*/withdraw", API + "/loans/*/repayments").hasAuthority(BORROWER);
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesFromToken());
        return converter;
    }

    /** "roles": ["USER","ADMIN"] -> ROLE_USER, ROLE_ADMIN;  "mode": "LENDER" -> MODE_LENDER. */
    private static Converter<Jwt, Collection<GrantedAuthority>> authoritiesFromToken() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");

        return jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>(roles.convert(jwt));
            AccountType mode = AccountType.fromMode(jwt.getClaimAsString(TokenService.MODE_CLAIM));
            if (mode != null) {
                authorities.add(new SimpleGrantedAuthority(mode.authority()));
            }
            return authorities;
        };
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
