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
     * The ONLY authentication mechanism in the app — there is no
     * HTTP session and no cookie anymore. Every request (API calls
     * under /api/v1/** and the Thymeleaf-rendered pages alike) is
     * authenticated per-request from an "Authorization: Bearer
     * <token>" header. It quietly steps aside for requests with no
     * Bearer header, which is what leaves truly public routes (see
     * the permitAll matchers below) unauthenticated instead of
     * erroring out.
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
                                "/auth/signup/worker"
                        )
                        .permitAll()


                        /*
                         * Forgot/reset password must be reachable by
                         * someone who is, by definition, not logged in.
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
                         * Thymeleaf /payment/** rule above.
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

                /*
                 * CSRF protection defends against a browser silently
                 * sending an ambient credential (a cookie) it holds
                 * for this site. There is no cookie anymore — every
                 * request must explicitly attach an Authorization:
                 * Bearer header, which a third-party page cannot
                 * forge on a victim's behalf — so CSRF simply does
                 * not apply to this app anymore.
                 */
                .csrf(
                        csrf -> csrf.disable()
                )

                .headers(headers -> headers
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .preload(true)
                                .maxAgeInSeconds(31536000)
                        )
                        .frameOptions(frame -> frame.deny())
                        .contentSecurityPolicy(csp -> csp
                                .policyDirectives("default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; object-src 'none'; frame-ancestors 'none';")
                        )
                )


                // =================================================
                // SESSION
                // =================================================

                /*
                 * No HTTP session is ever created. Every request is
                 * authenticated fresh from its Authorization: Bearer
                 * header by jwtAuthenticationFilter below — there is
                 * nothing left for Spring Security to store between
                 * requests, and no session cookie is ever issued.
                 */
                .sessionManagement(session -> session

                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )


                // =================================================
                // JWT FILTER
                // =================================================

                /*
                 * Without this line the filter class exists but never
                 * runs, and every request falls through with no
                 * authentication at all.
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
