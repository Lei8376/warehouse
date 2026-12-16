package com.warehouse.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.warehouse.common.ErrorCode;
import com.warehouse.common.Result;
import com.warehouse.security.BrowserSession;
import com.warehouse.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final UserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;
    private final BrowserSession browserSession;

    @Value("${warehouse.security.secure-cookie:true}")
    private boolean secureCookie;

    @Value("${warehouse.security.allowed-origins:}")
    private List<String> allowedOrigins;

    private static final String[] WHITE_LIST = {
            "/auth/login", "/auth/register", "/auth/logout", "/auth/refresh", "/auth/csrf",
            "/payment/wechat/notify"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfTokens())
                .ignoringRequestMatchers(request -> {
                    String path = request.getServletPath();
                    if ("/payment/wechat/notify".equals(path) || "/auth/refresh".equals(path)) return true;
                    String authorization = request.getHeader("Authorization");
                    return !path.startsWith("/auth/") && browserSession.cookieToken(request) == null
                            && authorization != null && authorization.startsWith("Bearer ");
                }))
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(WHITE_LIST).permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/doc.html", "/webjars/**").hasRole("ADMIN")
                .requestMatchers("/admin/user/customers").hasAuthority("MODULE_SHIPPING")
                .requestMatchers("/admin/user/**").hasAuthority("MODULE_PERSONNEL")
                .requestMatchers("/admin/finance/**", "/admin/reconcile/**").hasAuthority("MODULE_FINANCE")
                .requestMatchers("/admin/**").hasAuthority("MODULE_SHIPPING")
                // 货代专属接口
                .requestMatchers("/agent/**").hasRole("AGENT")
                // 用户端接口（用户、货代、管理员均可）
                .requestMatchers("/user/**").hasAnyRole("USER", "AGENT", "ADMIN")
                // 其他接口需认证
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(401);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    response.getWriter().write(objectMapper.writeValueAsString(Result.fail(ErrorCode.UNAUTHORIZED)));
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(403);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    boolean csrfRejected = accessDeniedException instanceof MissingCsrfTokenException
                            || accessDeniedException instanceof InvalidCsrfTokenException;
                    var failure = csrfRejected ? Result.fail(40301, "请求校验已失效") : Result.fail(ErrorCode.FORBIDDEN);
                    response.getWriter().write(objectMapper.writeValueAsString(failure));
                })
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private CookieCsrfTokenRepository csrfTokens() {
        CookieCsrfTokenRepository repository = new CookieCsrfTokenRepository();
        repository.setCookieName(secureCookie ? "__Host-warehouse_csrf" : "warehouse_csrf");
        repository.setCookieCustomizer(cookie -> cookie.path("/").secure(secureCookie)
                .httpOnly(true).sameSite("Strict"));
        return repository;
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins.stream().map(String::trim)
                .filter(origin -> !origin.isEmpty() && !origin.contains("*")).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        config.setAllowedHeaders(List.of("Content-Type", "Authorization", "X-XSRF-TOKEN", "Refresh-Token"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
