package com.overlay.overlay.game.core.chat;

/**
 * NPC 와의 대화 규칙. 한 아바타가 NPC 한 명과 windowMinutes 분 동안 limit 번까지 대화할 수 있다.
 * 값은 모두 설정(game.npc-chat.*)에서 읽는다.
 */
public record ChatPolicy(int limit, int windowMinutes, int maxMessageLength) {

  public ChatPolicy {
    if (limit < 1) {
      throw new IllegalArgumentException("대화 횟수는 1 이상이어야 합니다: " + limit);
    }
    if (windowMinutes < 1) {
      throw new IllegalArgumentException("대화 횟수 기간(분)은 1 이상이어야 합니다: " + windowMinutes);
    }
    if (maxMessageLength < 1) {
      throw new IllegalArgumentException("메시지 최대 길이는 1 이상이어야 합니다: " + maxMessageLength);
    }
  }
}