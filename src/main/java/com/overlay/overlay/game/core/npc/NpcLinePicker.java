package com.overlay.overlay.game.core.npc;

import com.overlay.overlay.game.core.random.SeededRandom;
import java.util.List;

/**
 * NPC 대사 목록에서 하나를 고른다. 같은 입력이면 언제나 같은 대사가 나온다.
 * 인사말은 (NPC, 아바타, 시간대)로 고르기 때문에, 한 시간대 안에서는 화면을 새로 열어도 같은 말을 한다.
 * 시드 입력에는 문자열이나 숫자처럼 표현이 안정적인 값만 넘길 것.
 */
public final class NpcLinePicker {

  private NpcLinePicker() {
  }

  /** 대사가 없으면 null */
  public static String pick(List<String> lines, Object... seedParts) {
    if (lines == null || lines.isEmpty()) {
      return null;
    }
    return lines.get(SeededRandom.of(seedParts).nextInt(lines.size()));
  }
}