package net.workBridge.WorkBridge.config;

import net.workBridge.WorkBridge.security.ApiAccessDeniedHandler;
import net.workBridge.WorkBridge.security.ApiAuthenticationEntryPoint;
import net.workBridge.WorkBridge.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class SpringSecurity {

    @Autowired
    private ApiAuthenticationEntryPoint
            apiAuthenticationEntryPoint;


    @Autowired
    private ApiAccessDeniedHandler
            apiAccessDeniedHandler;


    /*
     * Handles Authorization: Bearer <token> requests for the
     * /api/v1/** JWT surface. It quietly steps aside for requests
     * with no Bearer header, so it is safe to run in front of the
     * session-based browser routes as well.
     */
    @Autowired
    private JwtAuthenticationFilter
            jwtAuthenticationFilter;


    /*
     * Comma-separated list of frontend origins allowed to call this
     * API from a browser. Defaults to common local dev ports so the
     * app still works out of the box — set WORKBRIDGE_ALLOWED_ORIGINS
     * to your real frontend's origin(s) before deploying, or browser
     * requests from it will be silently blocked by CORS.
     */
    @Value("${workbridge.allowed-origins:http://localhost:3000,http://localhost:5173}")
    private String allowedOrigins;


    // ====================================================
    // SESSION REGISTRY LISTENER
    // ====================================================

    /*
     * Without this, maximumSessions(1) + maxSessionsPreventsLogin(true)
     * below silently breaks in a way that's easy to miss in testing
     * but hits every real user eventually: Spring Security's
     * SessionRegistry only finds out a session has ended (browser
     * closed without logging out, session timed out, container
     * restarted) via ServletContext session-destroyed events. Nothing
     * publishes those events into Spring's ApplicationContext unless
     * this listener is registered — so the registry keeps believing a
     * long-dead session is still "the one active session" for that
     * account, and maxSessionsPreventsLogin(true) then refuses every
     * subsequent login attempt for that user until the session
     * happens to be evicted some other way. This is also exactly the
     * scenario PasswordResetService's revokeAllForUser() comment
     * describes wanting to prevent (kicking out a stale/compromised
     * session) — without this listener, a stale browser session
     * doesn't fully go away just because the JWT refresh tokens were
     * revoked.
     */
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }


    // ====================================================
    // CORS
    // ====================================================

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        /*
         * A stray space after a comma in the env var — e.g.
         * "https://app.example.com, https://admin.example.com",
         * which is how people naturally type these — would leave
         * the second origin as " https://admin.example.com". CORS
         * origin matching is exact-string, and a browser's Origin
         * header never has leading whitespace, so that origin would
         * silently never match and every request from it would be
         * blocked with no obvious cause. Same class of bug as the
         * admin-report recipient list — trim each entry.
         */
        List<String> origins =
                Arrays.stream(allowedOrigins.split(","))
                        .map(String::trim)
                        .filter(origin -> !origin.isEmpty())
                        .collect(java.util.stream.Collectors.toList());

        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(
                Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }


    // ====================================================
    // SECURITY FILTER CHAIN
    // ====================================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        CookieCsrfTokenRepository
                csrfTokenRepository =
                CookieCsrfTokenRepository
                        .withHttpOnlyFalse();


        return http

                // =================================================
                // CORS
                // =================================================

                /*
                 * Defining corsConfigurationSource() above does nothing
                 * on its own — Spring Security only applies it once
                 * it's referenced here. Without this line, browser
                 * requests from the frontend's origin would be silently
                 * blocked, same class of bug as the JWT filter earlier.
                 */
                .cors(cors -> cors
                        .configurationSource(
                                corsConfigurationSource()
                        )
                )


                // =================================================
                // AUTHORIZATION
                // =================================================

                .authorizeHttpRequests(request -> request


                        // -----------------------------------------
                        // PUBLIC AUTHENTICATION
                        // -----------------------------------------

                        .requestMatchers(
                                "/auth/signup/user",
                                "/auth/signup/worker",
                                "/auth/login"
                        )
                        .permitAll()


                        /*
                         * Forgot/reset password must be reachable by
                         * someone who is, by definition, not logged in.
                         * Unlike login/signup above, these are
                         * server-rendered forms (GET shows the page,
                         * POST submits it) so they keep normal CSRF
                         * protection instead of being CSRF-ignored —
                         * same pattern as the quotation/completion
                         * action-link pages.
                         */
                        .requestMatchers(
                                "/auth/forgot-password",
                                "/auth/reset-password"
                        )
                        .permitAll()


                        // -----------------------------------------
                        // JWT API AUTHENTICATION
                        // -----------------------------------------

                        /*
                         * A caller with no token yet must be able to
                         * reach login/refresh, or the JWT API can
                         * never be used at all.
                         */
                        .requestMatchers(
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh"
                        )
                        .permitAll()


                        // -----------------------------------------
                        // PAYMENT WEBHOOK (RAZORPAY)
                        // -----------------------------------------

                        /*
                         * Razorpay's servers call this endpoint directly.
                         * They hold no session and no JWT, so this route
                         * must stay open at the Spring Security layer.
                         * Authenticity is verified inside the controller
                         * via the X-Razorpay-Signature HMAC check.
                         */
                        .requestMatchers(
                                "/api/v1/webhooks/razorpay/**"
                        )
                        .permitAll()


                        // -----------------------------------------
                        // LOGOUT
                        // -----------------------------------------

                        .requestMatchers(
                                "/auth/logout"
                        )
                        .authenticated()


                        // -----------------------------------------
                        // ACTUATOR
                        // -----------------------------------------

                        /*
                         * Operational information is sensitive.
                         *
                         * Only administrators can access health,
                         * metrics and application information.
                         */
                        .requestMatchers(
                                "/actuator/**"
                        )
                        .hasRole("ADMIN")


                        // -----------------------------------------
                        // ADMIN
                        // -----------------------------------------

                        .requestMatchers(
                                "/admin/**"
                        )
                        .hasRole("ADMIN")


                        // -----------------------------------------
                        // WORKER
                        // -----------------------------------------

                        .requestMatchers(
                                "/worker/**"
                        )
                        .hasRole("WORKER")


                        // -----------------------------------------
                        // PUBLIC DISCOVERY ANALYTICS
                        // -----------------------------------------

                        /*
                         * PublicAnalyticsController (package
                         * ...analytics.publicapi) is mapped under
                         * /user/analytics/** — top-rated workers,
                         * trending services, city availability, etc.
                         * This data is meant to be visible to a
                         * visitor who hasn't signed up yet (e.g. a
                         * homepage). Without this rule it silently
                         * fell through to the /user/** hasRole(USER)
                         * rule below, so "public" discovery data was
                         * actually locked behind login the whole time.
                         * Must stay above the /user/** rule — Spring
                         * Security uses first-match-wins ordering.
                         */
                        .requestMatchers(
                                "/user/analytics/**"
                        )
                        .permitAll()


                        // -----------------------------------------
                        // USER
                        // -----------------------------------------

                        .requestMatchers(
                                "/user/**"
                        )
                        .hasRole("USER")


                        // -----------------------------------------
                        // SERVICE REQUEST
                        // -----------------------------------------

                        .requestMatchers(
                                "/request/accept",
                                "/request/sendQuotation"
                        )
                        .permitAll()


                        .requestMatchers(
                                "/request/service-request/**"
                        )
                        .hasRole("USER")


                        // -----------------------------------------
                        // QUOTATION
                        // -----------------------------------------

                        .requestMatchers(
                                "/quotation/**"
                        )
                        .hasRole("USER")


                        // -----------------------------------------
                        // PAYMENT
                        // -----------------------------------------

                        .requestMatchers(
                                "/payment/**"
                        )
                        .hasRole("USER")


                        /*
                         * The JWT payments API had no explicit role rule
                         * and was falling through to the generic
                         * anyRequest().authenticated() below — meaning
                         * any authenticated principal (any role) could
                         * call it, not just users. Matching the
                         * session-based rule above.
                         */
                        .requestMatchers(
                                "/api/v1/payments/**"
                        )
                        .hasRole("USER")


                        // -----------------------------------------
                        // RATING
                        // -----------------------------------------

                        .requestMatchers(
                                "/rating/admin/**"
                        )
                        .hasRole("ADMIN")


                        .requestMatchers(
                                "/rating/**"
                        )
                        .hasRole("USER")


                        // -----------------------------------------
                        // COMPLETION TOKEN LINKS
                        // -----------------------------------------

                        .requestMatchers(
                                "/completion/yes",
                                "/completion/no"
                        )
                        .permitAll()


                        // -----------------------------------------
                        // DEFAULT
                        // -----------------------------------------

                        .anyRequest()
                        .authenticated()
                )


                // =================================================
                // 401 / 403
                // =================================================

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                apiAuthenticationEntryPoint
                        )

                        .accessDeniedHandler(
                                apiAccessDeniedHandler
                        )
                )


                // =================================================
                // CSRF
                // =================================================

                .csrf(csrf -> csrf
 
                        .csrfTokenRepository(
                                csrfTokenRepository
                        )
 
                        .ignoringRequestMatchers(
                                "/auth/signup/user",
                                "/auth/signup/worker",
                                "/auth/login"
                        )
                )

                .headers(headers -> headers
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .preload(true)
                                .maxAgeInSeconds(31536000)
                        )
                        .frameOptions(frame -> frame.deny())
                        .contentSecurityPolicy(csp -> csp
                                /*
                                 * script-src/frame-src/connect-src/img-src carry an
                                 * explicit allowance for Razorpay's own domains.
                                 * checkout.js MUST be loaded from
                                 * checkout.razorpay.com directly (Razorpay's PCI
                                 * compliance requirement — it cannot be bundled or
                                 * self-hosted), it opens payment methods in an
                                 * embedded iframe/popup from api.razorpay.com, and
                                 * it calls home to those domains for the actual
                                 * charge + fraud-signal beacons. Without these the
                                 * "Pay now" button silently does nothing — the
                                 * script never loads and no error is obvious to a
                                 * user, only in the browser console.
                                 */
                                .policyDirectives("default-src 'self'; img-src 'self' data: https://*.razorpay.com; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline' https://checkout.razorpay.com; frame-src https://api.razorpay.com https://checkout.razorpay.com; connect-src 'self' https://api.razorpay.com https://checkout.razorpay.com https://lumberjack.razorpay.com; object-src 'none'; frame-ancestors 'none';")
                        )
                )
 
 
                // =================================================
                // SESSION
                // =================================================

                .sessionManagement(session -> session

                        .sessionCreationPolicy(
                                SessionCreationPolicy.IF_REQUIRED
                        )

                        .sessionFixation(
                                sessionFixation ->
                                        sessionFixation
                                                .changeSessionId()
                        )

                        .maximumSessions(1)

                        .maxSessionsPreventsLogin(
                                true
                        )
                )


                // =================================================
                // JWT FILTER
                // =================================================

                /*
                 * Without this line the filter class exists but never
                 * runs, and every request to /api/v1/** falls through
                 * with no authentication at all.
                 */
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )


                .build();
    }


    // ====================================================
    // AUTHENTICATION MANAGER
    // ====================================================

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {

        return configuration
                .getAuthenticationManager();
    }


    // ====================================================
    // PASSWORD ENCODER
    // ====================================================

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }
}
