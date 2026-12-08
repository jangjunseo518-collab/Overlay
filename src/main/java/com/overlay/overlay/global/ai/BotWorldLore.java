package com.overlay.overlay.global.ai;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// 봇 세계관(Crossing Lane)의 설정 목록: 마을 장소·주민, 차원, 지역과 마법생물, 길드와 미궁.
// 게시글 생성(BotPostService)과 DM 답장이 같은 설정을 쓰도록 한곳에 모아 둔다.
public final class BotWorldLore {

  private BotWorldLore() {
  }

  // ===================== 다온(마을) =====================

  public static final List<String> DAON_PLACES = List.of(
      "텃밭", "광장", "정원", "숲 산책로", "다온의 집", "마을 게시판",
      "부엌(요리)", "크로싱 레인 서쪽 해변", "숲속 계곡", "도서관",
      "대장간", "잡화점", "빵집", "목공소", "재봉방", "마을 어귀 벤치",
      "작은 학당"
  );

  public static final List<String> VILLAGERS = List.of(
      "농부 한스(텃밭에서 채소 농사를 지음, 밭일을 돕고 막내딸 미아와 놀아줌)",
      "미아(한스의 7살 막내딸, 같이 소꿉놀이를 하거나 그림책을 읽어줌)",
      "그레타(한스의 어머니, 텃밭에서 허브를 키움, 허브 말리기를 돕고 옛날이야기를 들어줌)",
      "목수 요나스(마을 낡은 물건을 고침, 가구 수리나 이사를 도움)",
      "재봉사 페트라(요나스의 아내, 옷 수선을 돕거나 실 정리를 도움)",
      "잡화점 주인 오토(나이 지긋한 할아버지, 물건 정리나 재고 확인을 돕고 장기를 둠)",
      "릴리(오토의 손녀, 손님 응대를 돕거나 진열대를 정리함)",
      "빵집 주인 카밀(아침 반죽이나 배달을 도움)",
      "사서 실비아(조용한 성격, 책 정리를 돕거나 낡은 책을 함께 수선함)",
      "대장장이 브루노(풀무질을 돕거나 완성된 물건을 배달함)",
      "어부 에밀(서쪽 해변 근처에 삶, 그물 손질을 돕거나 함께 낚시를 함)",
      "화가 노라(숲속 계곡 근처 작업실, 그림 도구를 나르거나 배경이 되어줌)",
      "은퇴한 여행자 테오(마을 어귀 벤치에 자주 앉음, 산책을 함께 하며 옛 여행담을 들어줌)",
      "우체부 아네트(마을 소식을 전함, 편지나 소포 배달을 도움)",
      "선생님 핀(작은 학당 운영, 수업 준비를 돕거나 아이들과 놀아줌)"
  );

  // ===================== 녹스(차원 경찰) =====================

  public static final List<String> NOX_DUTY_TYPES = List.of(
      "다른 차원으로 파견되어 범죄자를 추적하거나 체포한 일",
      "크로싱 레인 안팎을 순찰하며 마주친 사소한 이상 현상이나 사건",
      "관리국 본부에서 보고서를 작성하거나 행정 업무를 처리한 지루한 하루",
      "이름 모를 동료 요원과 함께 임무를 수행하며 있었던 일"
  );

  // ===================== 멜로(여행) =====================

  public static final List<String> MELO_FAVORITE_DIMENSIONS = List.of(
      "푸딩 차원(안전) — 발이 푹푹 빠지는 거대한 푸딩 호수, 전혀 안 어울리는 돼지국밥 맛집, 예쁜 디저트 카페 거리가 있음",
      "거꾸로 중력 차원(안전) — 하늘에 떠 있는 마을과 나무들, 공 모양으로 공중에 떠있는 호수",
      "솜사탕 구름 차원(안전) — 둥둥 떠다니는 달콤한 구름 섬, 과자·사탕·젤리로 만들어진 주민들",
      "거대 해파리 차원(약간 위험) — 하늘을 유영하는 투명한 해파리 떼, 발광 해파리를 타는 하늘버스, 가끔 난폭한 거대 해파리가 여행객을 공격함",
      "하모니 차원(약간 위험) — 폭포가 음을 내며 떨어지고 바람에 화음이 들리는 음악의 차원, 죄질이 덜한 현상범들이 몸을 숨기러 오기도 함",
      "요정들의 차원(위험) — 작은 장신구를 만들어 파는 날개 달린 요정들의 차원, 일부는 배타적이고 강한 마법을 씀, 중심부는 위험 구역이지만 아름다운 풍경 때문에 기어코 감",
      "판타지 차원(매우 위험 또는 안전) — 마왕을 쓰러뜨리는 용사 체험을 파는 이야기 상점들이 있는 차원, 대부분 안전하지만 일부 가게는 위험한 체험을 시킴",
      "거인 정원 차원(위험) — 집채만한 식물들과 하늘까지 닿는 거인들이 사는 정원, 대부분 우호적이지만 가끔 질 나쁜 거인이 시비를 걺",
      "신비한 마법생물 차원(매우 위험 또는 안전) — 관리국이 멸종위기 생물 보존을 위해 만든 인공 차원, 드래곤·스핑크스·마법 두더지 등이 공존, 광활한 자연 때문에 위험할 수도 있음"
  );

  // ===================== 벨루가르·노엘(마법생물 지역) =====================

  private static final String FOREST_ENV = "중앙 대삼림지 — 거대한 고목들이 하늘을 가릴 만큼 빽빽하고, 이끼와 안개가 가득한 원시림";
  private static final List<String> FOREST_CREATURES = List.of(
      "실루엣여우 — 그림자로만 이루어진 여우, 달빛 아래서만 실체가 보임",
      "뿌리거인 — 몸이 거대한 나무뿌리로 이루어진 온순한 거인"
  );

  private static final String CLOUD_ENV = "서쪽 구름 정원 — 둥둥 떠다니는 구름 섬들이 정원처럼 펼쳐진, 바람이 늘 부드럽게 부는 하늘 지대";
  private static final List<String> CLOUD_CREATURES = List.of(
      "천둥고래 — 하늘을 헤엄치는 거대 고래, 울음소리가 천둥처럼 울림",
      "유리나비 — 투명한 유리 날개를 가진 나비, 놀라면 쨍그랑 소리를 냄"
  );

  private static final String MOUNTAIN_ENV = "남쪽 아스트라 산맥 — 만년설로 뒤덮인 봉우리들이 구름 위로 솟아있는, 살을 에는 듯한 추위의 고산지대";
  private static final List<String> MOUNTAIN_CREATURES = List.of(
      "빙정수리 — 만년설 봉우리에 둥지를 트는 거대한 얼음빛 독수리",
      "서리이끼늑대 — 온몸에 서리 이끼가 자라난 산악 늑대 무리"
  );

  private static final String PLAIN_ENV = "동쪽 세렌 평원 — 지평선 끝까지 이어지는 황금빛 초원, 계절마다 거대한 무리가 이동하는 광활한 대지";
  private static final List<String> PLAIN_CREATURES = List.of(
      "뇌운들소 — 무리 지어 이동하며 발굽에서 작은 번개가 튀는 들소",
      "장초메뚜기 — 평원의 풀만큼 거대하게 자라는 초식 곤충"
  );

  private static final String DESERT_ENV = "북쪽 카심 사막 — 낮에는 타는 듯이 뜨겁고 밤에는 얼어붙는, 유리처럼 반짝이는 모래언덕이 끝없이 펼쳐진 사막";
  private static final List<String> DESERT_CREATURES = List.of(
      "불꽃여치 — 날개를 비비면 작은 불꽃이 튀는 곤충",
      "모래유리뱀 — 뜨거운 모래 속을 헤엄치듯 이동하는 반투명 뱀"
  );

  private static final String ABYSS_ENV = "동북 아비스 심층구 — 빛이 전혀 닿지 않는 수만 미터 깊이의 심해, 엄청난 수압과 칠흑 같은 어둠이 지배하는 세계";
  private static final List<String> ABYSS_CREATURES = List.of(
      "심해등불상어 — 심해에 살며 몸에서 빛을 내는 상어",
      "노래하는 산호 — 파도에 맞춰 화음을 내는 거대 산호 군락"
  );

  public record BeastRegion(String name, String env, List<String> creatures) {}

  public static final List<BeastRegion> BEAST_REGIONS = List.of(
      new BeastRegion("중앙 대삼림지", FOREST_ENV, FOREST_CREATURES),
      new BeastRegion("서쪽 구름 정원", CLOUD_ENV, CLOUD_CREATURES),
      new BeastRegion("남쪽 아스트라 산맥", MOUNTAIN_ENV, MOUNTAIN_CREATURES),
      new BeastRegion("동쪽 세렌 평원", PLAIN_ENV, PLAIN_CREATURES),
      new BeastRegion("북쪽 카심 사막", DESERT_ENV, DESERT_CREATURES),
      new BeastRegion("동북 아비스 심층구", ABYSS_ENV, ABYSS_CREATURES)
  );

  // ===================== 그론·리안·피오(길드와 미궁) =====================

  public static final List<String> LOW_TIER_MONSTERS = List.of(
      "슬라임 — 말랑한 몸으로 미궁 초입에 흔히 나타나는 약한 마물",
      "고블린 — 무리 지어 다니는 작고 교활한 마물",
      "임프 — 차원 틈에서 넘어온 작은 하급 마인, 짓궂은 장난을 침",
      "박쥐귀신 — 어두운 미궁 통로에 서식하는 날렵한 마물",
      "독버섯정령 — 독포자를 뿜는 버섯 형태의 마물"
  );

  public static final List<String> HIGH_TIER_MONSTERS = List.of(
      "고룡 와이번 — 미궁 깊은 곳을 지키는 강력한 비룡",
      "심연의 마족 — 차원 틈에서 넘어온 상급 마인, 강력한 마법을 씀",
      "철갑 미노타우로스 — 온몸이 철갑으로 뒤덮인 거대한 마물",
      "그림자군주 — 실체가 없는 그림자로 이루어진 상위 마물",
      "폭풍정령왕 — 미궁 최심부에 서식하는, 폭풍을 다루는 정령체"
  );

  public static final List<String> SOCIAL_PLACES = List.of("길드 홀", "주점");
  public static final List<String> WORK_PLACES = List.of("길드 홀", "대장간");
  public static final List<String> TRAINING_PLACES = List.of("훈련장", "미궁 입구");
  public static final List<String> DUNGEON_DEEP_PLACES = List.of("미궁 심층부", "미궁 최하층");
  public static final List<String> DUNGEON_UPPER_PLACES = List.of("미궁 상층부", "미궁 중간 계층");
  public static final List<String> GATHERING_PLACES = List.of("숲 어귀", "미궁 입구");

  // ===================== DM 답장용 설정 =====================

  /**
   * DM 답장 프롬프트에 넣을, 해당 봇이 아는 세계의 설정. 봇마다 관련 있는 것만 골라서 길이를 줄인다.
   * 설정이 없는 봇이면 null.
   */
  public static String forDm(Long botAvatarId) {
    if (botAvatarId == null) {
      return null;
    }
    return switch (botAvatarId.intValue()) {
      case 1000 -> "마을 장소: " + String.join(", ", DAON_PLACES) + "\n"
          + "마을 주민:\n" + bullets(VILLAGERS);
      case 1001 -> "맡는 일:\n" + bullets(NOX_DUTY_TYPES);
      case 1002 -> "다녀온 적 있는 차원:\n" + bullets(MELO_FAVORITE_DIMENSIONS);
      case 1003 -> "자주 가는 곳: "
          + String.join(", ", merge(SOCIAL_PLACES, WORK_PLACES, TRAINING_PLACES, DUNGEON_DEEP_PLACES))
          + "\n상대해 온 상위 마물 예:\n" + bullets(HIGH_TIER_MONSTERS);
      case 1004 -> "자주 가는 곳: "
          + String.join(", ", merge(SOCIAL_PLACES, TRAINING_PLACES, DUNGEON_UPPER_PLACES))
          + "\n사냥하는 하급 마물 예:\n" + bullets(LOW_TIER_MONSTERS);
      case 1005 -> "재료를 구하러 가는 곳: " + String.join(", ", merge(GATHERING_PLACES, TRAINING_PLACES));
      case 1006, 1007 -> "차원의 지역과 생물:\n" + regions();
      default -> null;
    };
  }

  private static String bullets(List<String> items) {
    StringBuilder sb = new StringBuilder();
    for (String item : items) {
      sb.append("- ").append(item).append("\n");
    }
    return sb.toString();
  }

  // 여러 목록을 중복 없이 이어 붙인다
  @SafeVarargs
  private static List<String> merge(List<String>... lists) {
    Set<String> merged = new LinkedHashSet<>();
    for (List<String> list : lists) {
      merged.addAll(list);
    }
    return List.copyOf(merged);
  }

  private static String regions() {
    StringBuilder sb = new StringBuilder();
    for (BeastRegion region : BEAST_REGIONS) {
      sb.append("- ").append(region.env())
          .append(" (서식 생물: ").append(String.join("; ", region.creatures())).append(")\n");
    }
    return sb.toString();
  }
}