package com.collegedaddy.config;

import com.collegedaddy.security.JwtAuthenticationFilter;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;

@Configuration
public class SecurityConfig {

  @Bean
  SecretKey jwtKey(@Value("${app.jwt.secret}") String s) {
    return Keys.hmacShaKeyFor(Decoders.BASE64.decode(s));
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource() {
    var c = new CorsConfiguration();
    c.setAllowedOrigins(List.of("http://localhost:5173"));
    c.setAllowedMethods(
      List.of("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS")
    );
    c.setAllowedHeaders(List.of("Authorization", "Content-Type"));
    var s = new UrlBasedCorsConfigurationSource();
    s.registerCorsConfiguration("/**", c);
    return s;
  }

  @Bean
  SecurityFilterChain filterChain(
    HttpSecurity h,
    JdbcTemplate db,
    SecretKey k
  ) throws Exception {
    return h
      .cors(c -> c.configurationSource(corsConfigurationSource()))
      .csrf(c -> c.disable())
      .sessionManagement(s ->
        s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
      )
      .authorizeHttpRequests(a ->
        a
          .requestMatchers("/api/v1/auth/**", "/actuator/health")
          .permitAll()
          .anyRequest()
          .authenticated()
      )
      .addFilterBefore(
        new JwtAuthenticationFilter(db, k),
        UsernamePasswordAuthenticationFilter.class
      )
      .build();
  }
}
