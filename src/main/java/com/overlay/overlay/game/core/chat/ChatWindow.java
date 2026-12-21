package com.overlay.overlay.game.core.chat;

import java.time.Instant;

/**
 * 대화 횟수를 세는 한 구간. 현실 시각을 windowMinutes 분 단위로 잘라서 번호를 붙인다.
 * 60분이면 정각마다 구간이 바뀌고, 같은 구간 안에서는 같은 번호가 나온다.
 * 아무것도 저장하지 않는 계산이라 서버가 재시작되어도 구간이 흔들리지 않는다.
 *
 * @param index  구간 번호 (1970-01-01T00:00Z 부터 센 순번)
 * @param start  구간 시작 시각
 * @param end    구간 끝 시각 (이 시각부터는 다음 구간이다)
 */
public record ChatWindow(long index, Instant start, Instant end) {

  public static ChatWindow of(Instant now, int windowMinutes) {
    if (windowMinutes < 1) {
      throw new IllegalArgumentException("구간 길이(분)는 1 이상이어야 합니다: " + windowMinutes);
    }
    long seconds = windowMinutes * 60L;
    long index = Math.floorDiv(now.getEpochSecond(), seconds);
    return new ChatWindow(index, Instant.ofEpochSecond(index * seconds),
        Instant.ofEpochSecond((index + 1) * seconds));
  }
}