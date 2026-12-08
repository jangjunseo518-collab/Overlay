package com.overlay.overlay.dm.bot;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

// 자리 비움 메시지 (Gemini를 호출하지 않는다). 아래 세 경우에 쓴다.
//  - 10분 구간의 마지막 답장
//  - 키·사용자 일일 한도를 넘었을 때
//  - Gemini 호출이 연속으로 실패했을 때
// 봇마다 말투에 맞춘 문구를 쓰고, 전용 문구가 없는 봇은 공통 문구를 쓴다.
public final class DmBotAwayMessages {

  private static final List<String> DEFAULT = List.of(
      "미안해요, 지금 잠깐 처리할 일이 생겼어요. 조금 있다가 다시 이야기해요!",
      "앗, 급하게 자리를 비워야 할 것 같아요. 이따가 이어서 얘기해요.",
      "잠시 다른 일 좀 하고 올게요. 조금만 기다려 주세요.",
      "지금은 바빠서 길게 이야기하기 어려워요. 나중에 다시 대화해요!",
      "잠깐 쉬었다 올게요. 이야기 즐거웠어요, 나중에 또 만나요.",
      "해야 할 일이 갑자기 생각났어요. 정리하고 다시 올게요!");

  private static final Map<Long, List<String>> BY_BOT = Map.of(
      // 다온: 친근한 존댓말, 짧고 담백
      1000L, List.of(
          "앗, 텃밭에 물 줄 시간을 놓칠 뻔했네요. 잠깐 다녀올게요.",
          "광장에 일이 생겼어요. 이따 다시 얘기해요.",
          "정원을 좀 돌봐야 해서요. 나중에 또 봐요.",
          "잠깐 마을 한 바퀴 돌고 올게요."),
      // 녹스: 딱딱하고 간결한 존댓말
      1001L, List.of(
          "순찰 시간입니다. 이만 가보겠습니다.",
          "보고서를 마저 써야 합니다. 나중에 이야기하죠.",
          "호출이 들어왔습니다. 자리를 비우겠습니다.",
          "업무가 밀렸습니다. 이만."),
      // 멜로: 밝고 가벼운 말투, 이모지 가끔
      1002L, List.of(
          "앗, 다음 차원 문이 닫힐 것 같아! 갔다 올게 ✨",
          "잠깐만요, 간식 사러 푸딩 차원 좀 다녀올게요~",
          "녹스한테 들키기 전에 도망쳐야겠다! 이따 봐!",
          "슬슬 또 떠날 시간이네. 나중에 얘기해줄게!"),
      // 그론: 짧고 거친 반말
      1003L, List.of(
          "길드 일이 밀렸다. 나중에 얘기하자.",
          "크하하 벌써 이런 시간이, 리안 녀석 훈련시켜야겠군. 이따 보자.",
          "미궁에서 연락이 왔다. 잠깐 갔다 오마.",
          "주점에 가봐야겠군. 나중에 다시 얘기하자."),
      // 리안: 활기차고 감탄사 많은 말투
      1004L, List.of(
          "앗, 훈련할 시간이에요! 나중에 다시 얘기해요!",
          "스승님이 부르셔서 가봐야 해요! 이따 봐요!",
          "퀘스트 하나 하러 다녀올게요! 나중에 또 얘기해요!",
          "미궁 갈 시간이에요! 다음에 또 얘기해!"),
      // 피오: 부드럽고 다정한 존댓말, 포션 용어
      1005L, List.of(
          "포션이 끓고 있어서 불을 봐야 해요. 이따 다시 얘기해요.",
          "재료 채집하러 다녀올게요. 나중에 또 이야기해요.",
          "약초를 말릴 시간이에요. 잠시 자리를 비울게요.",
          "새 포션 실험을 해야 해서요. 조금 뒤에 만나요."),
      // 벨루가르: 느긋한 반말, 고풍스러운 표현
      1006L, List.of(
          "허허, 졸음이 쏟아지는구나. 잠시 눈을 붙이겠다.",
          "차원 어귀에 다툼이 있는 모양이다. 나중에 이야기하자꾸나.",
          "낮잠 시간이로다. 다음에 또 보자.",
          "오래 이야기했더니 피곤하구나. 쉬었다 하자."),
      // 노엘: 차분하고 전문적인 존댓말
      1007L, List.of(
          "관찰 기록을 정리해야 합니다. 나중에 이야기하죠.",
          "개체 점검을 나가야 해서 자리를 비웁니다.",
          "북쪽 구역에서 신호가 왔습니다. 확인하고 오겠습니다.",
          "보고서 작성 시간입니다. 이따가 다시 이야기해요."));

  // 일일 한도를 다 썼을 때: {시각}에 한도가 풀리는 시각(예: "오후 5시")이 들어간다.
  static final String TIME_PLACEHOLDER = "{시각}";

  private static final List<String> LIMIT_DEFAULT = List.of(
      "오늘은 더 이야기하기 어려울 것 같아요. {시각}쯤이면 다시 얘기할 수 있을 거예요.");

  private static final Map<Long, List<String>> LIMIT_BY_BOT = Map.of(
      1000L, List.of(
          "오늘은 일이 많아서 더 이야기하기 어려울 것 같아요. {시각}쯤이면 한가해질 거예요.",
          "하루 일과가 꽉 찼어요. {시각}쯤이면 다시 얘기할 수 있을 거예요.",
          "오늘은 광장 일로 정신이 없네요. {시각}쯤이면 여유가 생길 거예요."),
      1001L, List.of(
          "이번 휴식 시간은 여기까지입니다. {시각}쯤 다시 이야기할 수 있을 겁니다.",
          "오늘 할당된 보고는 끝났습니다. {시각}쯤이면 가능합니다.",
          "금일 순찰 일정이 빈틈없이 찼습니다. {시각}쯤 다시 대화할 수 있습니다."),
      1002L, List.of(
          "오늘은 너무 많이 떠들었나 봐~ 힘이 다 빠졌어! {시각}쯤이면 다시 충전될 것 같아 ✨",
          "차원 이동을 너무 많이 했더니 어질어질해~ {시각}쯤이면 괜찮아질 거야!",
          "오늘 수다 할당량 끝! {시각}쯤이면 다시 떠들 수 있을 것 같아~"),
      1003L, List.of(
          "오늘은 말을 너무 많이 했군. {시각}쯤이면 다시 얘기할 수 있을 거다.",
          "오늘은 길드 일로 정신이 없다. {시각}쯤이면 한숨 돌릴 수 있겠지.",
          "크하하, 목이 다 쉬었군! {시각}쯤이면 다시 말할 수 있을 거다."),
      1004L, List.of(
          "으아, 훈련 가야하는데 늦었어요..! {시각}쯤이면 다시 휴식이간이에요!",
          "오늘 훈련을 너무 열심히 했나 봐요! {시각}쯤이면 회복될 거예요!",
          "미궁 탐사가 있었는데 잊고있었어요..!! {시각}쯤이면 돌아올 거예요!"),
      1005L, List.of(
          "오늘 준비한 포션이 다 떨어졌어요. 다시 만들어야 하는데.. {시각}쯤이면 새로 만들 수 있을 거예요.",
          "오늘은 재료가 다 떨어졌어요. {시각}쯤이면 채집을 마치고 다시 얘기할 수 있을 거예요.",
          "가마 불이 거의 꺼졌어요. 불을 다시 피우려면, {시각}쯤 돌아올게요."),
      1006L, List.of(
          "오늘은 이만 눈을 붙여야겠구나. {시각}쯤이면 깨어 있을 것이로다.",
          "오래 떠들었더니 기운이 다했구나. {시각}쯤이면 다시 이야기할 수 있을 게다.",
          "오늘은 쉬어야겠다. {시각}쯤이면 기력이 돌아오겠지."),
      1007L, List.of(
          "오늘의 기록은 여기까지입니다. {시각}쯤이면 다시 대화할 수 있습니다.",
          "금일 관찰 일정이 있어서 슬슬 가봐야 할 거 같습니다. {시각}쯤이면 여유가 생깁니다.",
          "벨루가르님이 부르시네요..! {시각}쯤이 다시 올게요."));

  private DmBotAwayMessages() {
  }

  // 해당 봇이 쓰는 문구 목록 (전용 문구가 없으면 공통 문구)
  public static List<String> forBot(Long botAvatarId) {
    if (botAvatarId == null) {
      return DEFAULT;
    }
    return BY_BOT.getOrDefault(botAvatarId, DEFAULT);
  }

  public static String random(Long botAvatarId) {
    List<String> messages = forBot(botAvatarId);
    return messages.get(ThreadLocalRandom.current().nextInt(messages.size()));
  }

  // 일일 한도 문구 목록 ({시각} 자리표시자 포함)
  public static List<String> limitTemplates(Long botAvatarId) {
    if (botAvatarId == null) {
      return LIMIT_DEFAULT;
    }
    return LIMIT_BY_BOT.getOrDefault(botAvatarId, LIMIT_DEFAULT);
  }

  // 일일 한도 문구 하나를 골라 {시각}을 채운다 (예: timeText = "오후 5시")
  public static String limitMessage(Long botAvatarId, String timeText) {
    List<String> messages = limitTemplates(botAvatarId);
    String template = messages.get(ThreadLocalRandom.current().nextInt(messages.size()));
    return template.replace(TIME_PLACEHOLDER, timeText);
  }

}