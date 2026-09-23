package net.workBridge.WorkBridge.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private final JwtService jwtService;

    private final UserDetailsService userDetailsService;


    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserDetailsService userDetailsService
    ) {
        this.jwtService =
                jwtService;

        this.userDetailsService =
                userDetailsService;
    }


    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorization =
                request.getHeader(
                        "Authorization"
                );


        String token = null;


        if (authorization != null &&
                authorization.startsWith(
                        "Bearer "
                )) {

            token =
                    authorization
                            .substring(7)
                            .trim();
        }


        /*
         * There is no cookie and no HTTP session anywhere in this
         * app, so a real browser navigation (clicking a link, a
         * server-side redirect, typing a URL) to one of the
         * Thymeleaf-rendered pages — /payment/checkout, /admin/**,
         * /worker/**, /user/**, /quotation/**, /rating/** — has no
         * way to attach a custom Authorization header; browsers only
         * do that for script-driven requests (fetch/XHR), never for
         * plain top-level navigation. Falling back to a `token`
         * query parameter on GET requests is what makes those pages
         * reachable at all under a JWT-only, cookie-less model.
         *
         * This is a real, known trade-off, not an oversight: a token
         * in a URL can end up in server access logs, browser history
         * and the Referer header sent to any third-party resource
         * the page loads. Because of that this fallback is GET-only
         * (state-changing POST/PUT/DELETE calls must still use the
         * header) and the token is still a short-lived access token
         * subject to the exact same revocation checks below.
         */
        if (token == null &&
                "GET".equalsIgnoreCase(
                        request.getMethod()
                )) {

            String queryToken =
                    request.getParameter(
                            "token"
                    );

            if (queryToken != null &&
                    !queryToken.isBlank()) {

                token =
                        queryToken.trim();
            }
        }


        if (token == null ||
                token.isBlank()) {

            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }


        try {

            Jwt jwt =
                    jwtService.decode(
                            token
                    );


            String userName =
                    jwt.getSubject();


            String jti =
                    jwt.getId();


            String role =
                    jwt.getClaimAsString(
                            "role"
                    );


            /*
             * Spring Security's JwtDecoder validates the signature,
             * issuer and normal JWT time claims before this point.
             */
            if (userName == null ||
                    userName.isBlank() ||
                    jti == null ||
                    jti.isBlank() ||
                    role == null ||
                    role.isBlank() ||
                    jwt.getIssuedAt() == null) {

                SecurityContextHolder.clearContext();

                filterChain.doFilter(
                        request,
                        response
                );

                return;
            }


            // ------------------------------------------------
            // Individual token revocation
            // ------------------------------------------------

            if (jwtService.isAccessTokenRevoked(
                    jti
            )) {

                SecurityContextHolder.clearContext();

                filterChain.doFilter(
                        request,
                        response
                );

                return;
            }


            // ------------------------------------------------
            // Account-wide token revocation
            // ------------------------------------------------

            if (jwtService
                    .isAccessTokenIssuedBeforeRevocation(
                            userName,
                            jwt.getIssuedAt()
                    )) {

                SecurityContextHolder.clearContext();

                filterChain.doFilter(
                        request,
                        response
                );

                return;
            }


            // ------------------------------------------------
            // Current account
            // ------------------------------------------------

            UserDetails userDetails =
                    userDetailsService
                            .loadUserByUsername(
                                    userName
                            );


            /*
             * This re-checks active=false for every API request.
             * Therefore account deactivation does not depend only
             * on the Redis revocation marker.
             */
            if (!userDetails.isEnabled()) {

                SecurityContextHolder.clearContext();

                filterChain.doFilter(
                        request,
                        response
                );

                return;
            }


            // ------------------------------------------------
            // Current role
            // ------------------------------------------------

            String currentAuthority =
                    userDetails
                            .getAuthorities()
                            .stream()
                            .findFirst()
                            .map(
                                    authority ->
                                            authority.getAuthority()
                            )
                            .orElse(null);


            if (currentAuthority == null ||
                    currentAuthority.isBlank()) {

                SecurityContextHolder.clearContext();

                filterChain.doFilter(
                        request,
                        response
                );

                return;
            }


            /*
             * Do not blindly trust the role stored in the JWT.
             * The Mongo-backed UserDetailsService is authoritative.
             */
            if (!currentAuthority.equals(
                    "ROLE_" +
                            normalizeRole(role)
            )) {

                SecurityContextHolder.clearContext();

                filterChain.doFilter(
                        request,
                        response
                );

                return;
            }


            UsernamePasswordAuthenticationToken
                    authentication =
                    UsernamePasswordAuthenticationToken.authenticated(
                            userDetails,
                            null,
                            List.of(
                                    new SimpleGrantedAuthority(
                                            currentAuthority
                                    )
                            )
                    );


            SecurityContextHolder
                    .getContext()
                    .setAuthentication(
                            authentication
                    );


        } catch (Exception exception) {

            SecurityContextHolder.clearContext();
        }


        filterChain.doFilter(
                request,
                response
        );
    }


    // ====================================================
    // NORMALIZE ROLE
    // ====================================================

    private String normalizeRole(
            String role
    ) {

        if (role.startsWith("ROLE_")) {

            return role.substring(
                    5
            );
        }


        return role;
    }
}
