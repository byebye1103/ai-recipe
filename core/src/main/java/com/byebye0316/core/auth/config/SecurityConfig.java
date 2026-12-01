package com.byebye0316.core.auth.config;

import com.byebye0316.common.enums.ResultCode;
import com.byebye0316.core.auth.filter.JwtAuthenticationFilter;
import com.byebye0316.common.utils.ResultWriter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@EnableWebSecurity
@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http)
            throws
            Exception {
        http.csrf(AbstractHttpConfigurer::disable)
            .cors(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.requestMatchers(
                                                       "/query",
                                                       "/auth/login",
                                                       "/auth/register",
                                                       "/auth/captcha",
                                                       "/ai/lists",
                                                       "/ai/query",
                                                       "/notification/stream",
                                                       "/upload/image/**",
                                                       "/doc.html",
                                                       "/doc.html/**",
                                                       "/swagger-ui.html",
                                                       "/swagger-ui/**",
                                                       "/swagger-resources/**",
                                                       "/v3/api-docs/**",
                                                       "/v3/api-docs-ext",
                                                       "/webjars/**",
                                                       "/favicon.ico",
                                                       "/actuator/**"
                                                               )
                                               .permitAll()
                                               .anyRequest()
                                               .authenticated())
            .exceptionHandling(exception -> exception.authenticationEntryPoint((request, response, authException) -> ResultWriter.write(
                                                             response,
                                                             ResultCode.UNAUTHORIZED
                                                                                                                                       ))
                                                     .accessDeniedHandler((request, response, accessDeniedException) -> ResultWriter.write(
                                                             response,
                                                             ResultCode.FORBIDDEN
                                                                                                                                          )))
            .addFilterBefore(
                    jwtAuthenticationFilter,
                    UsernamePasswordAuthenticationFilter.class
                            );

        return http.build();
    }
}
