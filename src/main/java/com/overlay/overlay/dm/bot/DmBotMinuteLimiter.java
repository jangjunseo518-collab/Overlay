package com.overlay.overlay.dm.bot;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

// 키 그룹별로 "최근 1분 안의 호출 수"를 서버 메모리에서 센다
class DmBotMinuteLimiter {

  private static final long WINDOW_MILLIS = 60_000L;

  private final int limit;
  private final Map<String, Deque<Long>> calls = new HashMap<>();

  DmBotMinuteLimiter(int limit) {
    this.limit = limit;
  }

  // 한도 안이면 이번 호출을 기록하고 true
  synchronized boolean tryAcquire(String key, long nowMillis) {
    Deque<Long> times = calls.computeIfAbsent(key, k -> new ArrayDeque<>());
    while (!times.isEmpty() && nowMillis - times.peekFirst() >= WINDOW_MILLIS) {
      times.pollFirst();
    }
    if (times.size() >= limit) {
      return false;
    }
    times.addLast(nowMillis);
    return true;
  }
}