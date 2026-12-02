package com.texos.texos_backend.config;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.util.StringUtils;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import com.texos.texos_backend.observability.DashboardSecurityTimingFilter;

@Configuration
public class SecurityConfig {

    @Value("${app.frontend-origin}")
    private String frontendOrigin;

    @Value("${app.customer-base-url:}")
    private String customerBaseUrl;

    @Value("${app.auth.cookie.secure:true}")
    private boolean cookieSecure;

    @Value("${app.auth.cookie.same-site:Lax}")
    private String cookieSameSite;

    @Value("${app.auth.cookie.domain:}")
    private String cookieDomain;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException("TexOS uses token-based authentication.");
        };
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        Set<String> allowedOrigins = new LinkedHashSet<>();
        addAllowedOrigins(allowedOrigins, frontendOrigin);
        addAllowedOrigins(allowedOrigins, customerBaseUrl);
        configuration.setAllowedOrigins(new ArrayList<>(allowedOrigins));
        configuration.setAllowedMethods(Arrays.asList(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList(
                "Accept", "Authorization", "Content-Type", "X-XSRF-TOKEN", "X-Requested-With"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    // Prevent Spring Boot from registering these filters twice as servlet filters.
    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(
            JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<AuthRateLimitFilter> authRateLimitFilterRegistration(
            AuthRateLimitFilter filter) {
        FilterRegistrationBean<AuthRateLimitFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<ComplianceRateLimitFilter>
            complianceRateLimitFilterRegistration(ComplianceRateLimitFilter filter) {
        FilterRegistrationBean<ComplianceRateLimitFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<RestaurantAccessFilter> restaurantAccessFilterRegistration(
            RestaurantAccessFilter filter) {
        FilterRegistrationBean<RestaurantAccessFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<KitchenStaffAuthenticationFilter>
            kitchenStaffAuthenticationFilterRegistration(KitchenStaffAuthenticationFilter filter) {
        FilterRegistrationBean<KitchenStaffAuthenticationFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<OrderApprovalStaffAuthenticationFilter>
            orderApprovalStaffAuthenticationFilterRegistration(
                    OrderApprovalStaffAuthenticationFilter filter) {
        FilterRegistrationBean<OrderApprovalStaffAuthenticationFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            AuthRateLimitFilter authRateLimitFilter,
            ComplianceRateLimitFilter complianceRateLimitFilter,
            KitchenStaffAuthenticationFilter kitchenStaffAuthenticationFilter,
            OrderApprovalStaffAuthenticationFilter orderApprovalStaffAuthenticationFilter,
            RestaurantAccessFilter restaurantAccessFilter,
            DashboardSecurityTimingFilter dashboardSecurityTimingFilter) throws Exception {

        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfTokenRepository())
                .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
                .requireCsrfProtectionMatcher(this::requiresCsrfProtection))
            .headers(headers -> headers
                .contentTypeOptions(contentTypeOptions -> {})
                .frameOptions(frameOptions -> frameOptions.deny())
                .referrerPolicy(referrer -> referrer
                    .policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'none'; frame-ancestors 'none'; base-uri 'none'")))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(jsonAuthenticationEntryPoint()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/owners/register").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/public/contact").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/google").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/forgot-password").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/reset-password").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/admin/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/admin/auth/logout").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/kitchen-staff/verify").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/public/order-approval/verify").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/public/order-approval/access").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/public/order-approval/push-config").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/subscriptions/plans").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/webhooks/phonepe").permitAll()
                .requestMatchers("/api/admin/**").hasRole("TEXOS_ADMIN")
                .requestMatchers("/api/kitchen-staff/**").hasRole("KITCHEN_STAFF")
                .requestMatchers("/api/order-approval/staff/**").hasRole("ORDER_APPROVER")
                .requestMatchers("/api/subscriptions/**").hasRole("OWNER")
                .requestMatchers("/api/announcements/**").hasRole("OWNER")
                .requestMatchers(HttpMethod.DELETE, "/api/customer/auth/account").permitAll()
                .requestMatchers("/api/public/customers/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/public/menu/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/loyalty/status").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/loyalty/balance").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/public/orders").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/public/orders/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/public/orders/**").permitAll()
                .requestMatchers("/ws/**").permitAll()
                .requestMatchers("/health").permitAll()
                .requestMatchers("/actuator/**").hasRole("TEXOS_ADMIN")
                // Every owner/restaurant management API requires a valid JWT.
                .requestMatchers("/api/owners/**").hasRole("OWNER")
                .requestMatchers("/api/restaurants/**").hasRole("OWNER")
                .requestMatchers("/api/auth/**").hasRole("OWNER")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(authRateLimitFilter, JwtAuthenticationFilter.class)
            .addFilterAfter(complianceRateLimitFilter, JwtAuthenticationFilter.class)
            .addFilterAfter(kitchenStaffAuthenticationFilter, JwtAuthenticationFilter.class)
            .addFilterAfter(orderApprovalStaffAuthenticationFilter, KitchenStaffAuthenticationFilter.class)
            .addFilterAfter(restaurantAccessFilter, OrderApprovalStaffAuthenticationFilter.class)
            .addFilterAfter(dashboardSecurityTimingFilter, AuthorizationFilter.class);

        return http.build();
    }

    private CookieCsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieCustomizer(cookie -> {
            cookie.sameSite(cookieSameSite)
                    .secure(cookieSecure)
                    .path("/");
            if (cookieDomain != null && !cookieDomain.isBlank()) {
                cookie.domain(cookieDomain.trim());
            }
        });
        return repository;
    }

    private boolean requiresCsrfProtection(jakarta.servlet.http.HttpServletRequest request) {
        String method = request.getMethod();
        if (HttpMethod.GET.matches(method)
                || HttpMethod.HEAD.matches(method)
                || HttpMethod.OPTIONS.matches(method)
                || HttpMethod.TRACE.matches(method)) {
            return false;
        }

        String path = request.getServletPath();
        if (!path.startsWith("/api/")
                || path.startsWith("/api/public/")
                || path.startsWith("/api/customer/")
                || path.startsWith("/api/kitchen-staff/")
                || path.startsWith("/api/order-approval/")
                || path.startsWith("/api/webhooks/")
                || path.equals("/api/owners/register")
                || path.equals("/api/auth/login")
                || path.equals("/api/auth/google")
                || path.equals("/api/auth/forgot-password")
                || path.equals("/api/auth/reset-password")
                || path.equals("/api/admin/auth/login")) {
            return false;
        }
        return true;
    }

    private static void addAllowedOrigins(Set<String> allowedOrigins, String configuredOrigins) {
        if (configuredOrigins == null || configuredOrigins.isBlank()) {
            return;
        }
        for (String configuredOrigin : configuredOrigins.split(",")) {
            String value = configuredOrigin.trim();
            if (value.isBlank()) {
                continue;
            }
            URI uri = URI.create(value);
            if (("https".equalsIgnoreCase(uri.getScheme())
                    || "http".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null) {
                String origin = uri.getScheme().toLowerCase() + "://" + uri.getHost().toLowerCase();
                if (uri.getPort() >= 0) {
                    origin += ":" + uri.getPort();
                }
                allowedOrigins.add(origin);
            }
        }
    }

    private static final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {
        private static final String RAW_CSRF_TOKEN_ATTRIBUTE =
                SpaCsrfTokenRequestHandler.class.getName() + ".RAW_TOKEN";
        private final CsrfTokenRequestAttributeHandler plainHandler =
                new CsrfTokenRequestAttributeHandler();
        private final XorCsrfTokenRequestAttributeHandler xorHandler =
                new XorCsrfTokenRequestAttributeHandler();

        @Override
        public void handle(
                jakarta.servlet.http.HttpServletRequest request,
                jakarta.servlet.http.HttpServletResponse response,
                Supplier<CsrfToken> csrfToken) {
            xorHandler.handle(request, response, csrfToken);
            request.setAttribute(RAW_CSRF_TOKEN_ATTRIBUTE, csrfToken.get().getToken());
        }

        @Override
        public String resolveCsrfTokenValue(
                jakarta.servlet.http.HttpServletRequest request,
                CsrfToken csrfToken) {
            if (StringUtils.hasText(request.getHeader(csrfToken.getHeaderName()))) {
                return plainHandler.resolveCsrfTokenValue(request, csrfToken);
            }
            return xorHandler.resolveCsrfTokenValue(request, csrfToken);
        }
    }

    public static String rawCsrfTokenAttribute() {
        return SpaCsrfTokenRequestHandler.RAW_CSRF_TOKEN_ATTRIBUTE;
    }

    private AuthenticationEntryPoint jsonAuthenticationEntryPoint() {
        return (request, response, exception) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"success\":false,\"message\":\"Authentication required\"}");
        };
    }
}
