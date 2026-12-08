package com.overlay.overlay.dm.bot;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

// 10분 구간의 마지막 답장으로 보내는 "자리 비움" 메시지 (Gemini를 호출하지 않는다)
public final class DmBotAwayMessages {

  static final List<String> ALL = List.of(
      "미안해요, 지금 잠깐 처리할 일이 생겼어요. 조금 있다가 다시 이야기해요!",
      "앗, 급하게 자리를 비워야 할 것 같아요. 이따가 이어서 얘기해요.",
      "잠시 다른 일 좀 하고 올게요. 금방 돌아올 테니 조금만 기다려 주세요.",
      "지금은 바빠서 길게 이야기하기 어려워요. 나중에 다시 대화해요!",
      "잠깐 쉬었다 올게요. 이야기 즐거웠어요, 조금 뒤에 또 만나요.",
      "해야 할 일이 갑자기 생각났어요. 정리하고 다시 올게요!");

  private DmBotAwayMessages() {
  }

  public static String random() {
    return ALL.get(ThreadLocalRandom.current().nextInt(ALL.size()));
  }
}
