package com.overlay.overlay.global.config;

import com.overlay.overlay.global.jwt.JwtAuthenticationFilter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

  private final JwtAuthenticationFilter jwtAuthenticationFilter;

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        // CSRF 비활성화 (REST API에선 보통 끔 - 세션 기반이 아니니까)
        .csrf(csrf -> csrf.disable())
       //cors 백엔드 포트 8080이 아닌 포트에서 오는 요청을 받는다.
        //어떤 포트에서 오는 걸 받을지는 corsConfigurationSource에서 정의.
        .cors(cors -> cors.configurationSource(corsConfigurationSource()))

        // 요청별 인가 규칙
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/auth/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
            .anyRequest().permitAll()   // 지금은 나머지도 일단 허용 (JWT 만들면 이 부분을 authenticated()로 변경)
        )
        .addFilterBefore(
            jwtAuthenticationFilter,
            UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }

  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();

    //setAllowedOrigins(List.of(...))-> 이 주소에서 오는 요청만 허용.
    configuration.setAllowedOrigins(List.of("http://localhost:5173"));
    //setAllowedMethods(List.of(...))-> 어떤 요청을 허용할지 선택
    configuration.setAllowedMethods(List.of("GET", "POST", "PATCH", "DELETE", "PUT"));
    //setAllowedHeaders(List.of(...) -> HTTP요청에 포함 가능한 헤더 정의(*= 모든 헤더 허용.)
    configuration.setAllowedHeaders(List.of("*"));
    //setAllowCredentials(true);-> 정보(토큰 등)를 포함한 요청도 허용
    configuration.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
  }

}
