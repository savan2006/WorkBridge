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
    // CORS
    // ====================================================

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        List<String> origins =
                Arrays.asList(allowedOrigins.split(","));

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
