package com.overlay.overlay.global.config;

import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

// /api/bots/** 는 X-Admin-Key 헤더가 서버의 ADMIN_API_KEY와 같을 때만 허용한다
@Component
public class AdminKeyInterceptor implements HandlerInterceptor {

  private static final String HEADER = "X-Admin-Key";

  private final byte[] adminKey;

  public AdminKeyInterceptor(@Value("${admin.api-key:}") String adminKey) {
    this.adminKey = adminKey.getBytes(StandardCharsets.UTF_8);
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
      Object handler) {
    String provided = request.getHeader(HEADER);

    // 서버에 키가 설정되지 않았으면 모두 거절한다 (설정 누락으로 열리지 않도록)
    if (adminKey.length == 0
        || provided == null
        || !MessageDigest.isEqual(adminKey, provided.getBytes(StandardCharsets.UTF_8))) {
      throw new CustomException(ErrorCode.ADMIN_ONLY);
    }
    return true;
  }
}