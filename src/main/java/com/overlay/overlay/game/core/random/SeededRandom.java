package com.overlay.overlay.game.core.random;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Random;

/**
 * 입력 값들로 만드는 결정적 난수. 같은 입력이면 언제 어디서 호출해도 같은 결과가 나온다.
 * NPC 위치, 날씨, 일일 퀘스트처럼 "저장하지 않고 계산"하는 공유 상태의 기반이다.
 *
 * 주의: 이 알고리즘(SHA-256 앞 8바이트 + java.util.Random)을 바꾸면 모든 NPC 위치와 날씨가
 * 한꺼번에 달라진다. 골든 값 테스트가 깨지면 바꾸지 말 것.
 * 입력으로는 String, 숫자, enum의 name() 처럼 표현이 안정적인 값만 넘길 것.
 */
public final class SeededRandom {

  private static final char SEPARATOR = '\u001F';

  private SeededRandom() {
  }

  public static long seed(Object... parts) {
    if (parts == null || parts.length == 0) {
      throw new IllegalArgumentException("시드 입력이 비어 있습니다.");
    }
    StringBuilder joined = new StringBuilder();
    for (int i = 0; i < parts.length; i++) {
      if (parts[i] == null) {
        throw new IllegalArgumentException("시드 입력에 null이 있습니다. index=" + i);
      }
      if (i > 0) {
        joined.append(SEPARATOR);
      }
      joined.append(parts[i]);
    }
    byte[] hash = sha256(joined.toString().getBytes(StandardCharsets.UTF_8));
    long seed = 0;
    for (int i = 0; i < Long.BYTES; i++) {
      seed = (seed << 8) | (hash[i] & 0xFF);
    }
    return seed;
  }

  public static Random of(Object... parts) {
    return new Random(seed(parts));
  }

  private static byte[] sha256(byte[] input) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(input);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256을 사용할 수 없습니다.", e);
    }
  }
}