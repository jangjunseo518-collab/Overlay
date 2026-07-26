package com.overlay.overlay.global.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtUtil {

  @Value("${jwt.secret}")
  private String secretKey;

  @Value("${jwt.access-token-expiration}")
  private long expiration;

  private SecretKey key;

  @PostConstruct
  public void init() {//처음 객체를 만들 때 한번만 실행됨(매번 하면 낭비니까 첫 1회만)
                      //문자열 secret을 실제 서명에 쓸 수 있는 Key 객체로 변환
    this.key = Keys.hmacShaKeyFor(secretKey.getBytes());
  }

  // 1. 토큰 생성
  public String createToken(Long userId) {
    Date now = new Date();
    Date expiryDate = new Date(now.getTime() + expiration);

    return Jwts.builder()
        .subject(String.valueOf(userId))
        .issuedAt(now)
        .expiration(expiryDate)
        .signWith(key)
        .compact();
  }

  // 2. 토큰에서 userId 추출
  public Long getUserId(String token) {
    Claims claims = Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload();

    return Long.valueOf(claims.getSubject());
  }

  // 3. 토큰 검증
  public boolean validateToken(String token) {
    try {
      Jwts.parser()
          .verifyWith(key)
          .build()
          .parseSignedClaims(token);
      return true;
    } catch (Exception e) {
      return false;
    }
  }
}