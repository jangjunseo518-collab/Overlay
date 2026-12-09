package com.overlay.overlay.global.ai;

import com.overlay.overlay.avatar.entity.AffinityLevel;

// 호감도 단계에 따라 프롬프트에 붙이는 "상대와의 관계" 지침
public final class AffinityPrompts {

  private AffinityPrompts() {
  }

  // 낯선 사이(또는 모름)는 지침을 붙이지 않는다. 지금과 똑같이 동작하고 토큰도 늘지 않는다
  public static String guide(AffinityLevel level) {
    if (level == null || level == AffinityLevel.STRANGER) {
      return "";
    }
    String relation = level == AffinityLevel.CLOSE
        ? "이 상대와는 자주 이야기를 나눈 친한 사이입니다. "
          + "안부를 묻거나 반가움을 가볍게 표현해도 좋습니다. "
          + "다만 말투와 성격은 위 캐릭터 설정을 벗어나지 말고, 과하게 친한 척하지 마세요."
        : "이 상대와는 몇 번 이야기를 나눠 서로 얼굴을 아는 사이입니다. "
          + "처음 만난 사람처럼 대하지 말고 아는 사람으로 자연스럽게 대하세요. "
          + "말투와 성격은 위 캐릭터 설정을 그대로 유지하세요.";
    return "[상대와의 관계]\n(" + relation + ")\n\n";
  }
}