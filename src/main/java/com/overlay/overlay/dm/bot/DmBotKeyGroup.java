package com.overlay.overlay.dm.bot;

// 같은 Gemini 키(같은 Google 프로젝트 한도)를 쓰는 봇끼리 묶는다.
// AiConfig의 봇-키 연결과 같게 유지해야 한다.
public final class DmBotKeyGroup {

  private DmBotKeyGroup() {
  }

  public static String of(Long botAvatarId) {
    if (botAvatarId == null) {
      throw new IllegalArgumentException("botAvatarId가 없습니다.");
    }
    return switch (botAvatarId.intValue()) {
      case 1000, 1003 -> "daon";    // 다온, 그론
      case 1002, 1004 -> "melo";    // 멜로, 리안
      case 1001, 1005 -> "nox";     // 녹스, 피오
      case 1006, 1007 -> "d";       // 벨루가르, 노엘
      default -> throw new IllegalArgumentException("키 그룹이 없는 봇입니다: " + botAvatarId);
    };
  }
}