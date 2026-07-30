package com.overlay.overlay.global.ai;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.post.repository.PostRepository;
import java.util.List;
import java.util.Map;
import java.util.Random;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class BotPostService {

  private static final Long DAON_AVATAR_ID = 1000L;
  private static final Long NOX_AVATAR_ID = 1001L;
  private static final Long MELO_AVATAR_ID = 1002L;
  private static final Long GRON_AVATAR_ID = 1003L;
  private static final Long RIAN_AVATAR_ID = 1004L;
  private static final Long FIO_AVATAR_ID = 1005L;
  private static final Long BELUGAR_AVATAR_ID = 1006L;
  private static final Long NOEL_AVATAR_ID = 1007L;

  // ===================== 공통 설정 =====================

  private static final String WORLD_INTRO = """
            세계관: 'Crossing Lane'은 서로 다른 차원의 길이 만나는 작은 마을이다.
                   매일 낯선 여행자들이 스쳐 지나가고, 가끔은 이곳에 정착하기도 한다.
            """;

  private static final String STYLE_GUIDE = """
            지침: 위 내용을 바탕으로, 실제 SNS에 남길 법한 짧은 글을 2~5문장으로
                  쓰세요. "오늘", "방금", "금일" 같은 시간 표현으로 문장을 시작하지
                  마세요. 대신 상황 묘사, 혼잣말, 감상, 대화체 등 다양한 방식으로
                  자연스럽게 시작하세요. 설명이나 캐릭터 소개 없이, 게시물 본문만
                  출력하세요.
            """;

  // ===================== 다온 =====================

  private static final List<String> DAON_PLACES = List.of(
      "텃밭", "광장", "정원", "숲 산책로", "다온의 집", "마을 게시판",
      "부엌(요리)", "크로싱 레인 서쪽 해변", "숲속 계곡", "도서관",
      "대장간", "잡화점", "빵집", "목공소", "재봉방", "마을 어귀 벤치",
      "작은 학당"
  );

  private static final List<String> VILLAGERS = List.of(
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

  private static final double DAON_INTERACTION_PROBABILITY = 0.15;
  private static final double DAON_HELP_VILLAGER_PROBABILITY = 0.35;
  private static final double DAON_SCENERY_PROBABILITY = 0.3;

  // ===================== 녹스 =====================

  private static final double NOX_INTERACTION_PROBABILITY = 0.3;

  private static final List<String> NOX_DUTY_TYPES = List.of(
      "다른 차원으로 파견되어 범죄자를 추적하거나 체포한 일",
      "크로싱 레인 안팎을 순찰하며 마주친 사소한 이상 현상이나 사건",
      "관리국 본부에서 보고서를 작성하거나 행정 업무를 처리한 지루한 하루",
      "이름 모를 동료 요원과 함께 임무를 수행하며 있었던 일"
  );

  // ===================== 멜로 =====================

  private static final double MELO_INTERACTION_PROBABILITY = 0.3;
  private static final double MELO_REVISIT_PROBABILITY = 0.2;

  private static final List<String> MELO_FAVORITE_DIMENSIONS = List.of(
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

  private record BeastRegion(String name, String env, List<String> creatures) {}

  private static final List<BeastRegion> BEAST_REGIONS = List.of(
      new BeastRegion("중앙 대삼림지", FOREST_ENV, FOREST_CREATURES),
      new BeastRegion("서쪽 구름 정원", CLOUD_ENV, CLOUD_CREATURES),
      new BeastRegion("남쪽 아스트라 산맥", MOUNTAIN_ENV, MOUNTAIN_CREATURES),
      new BeastRegion("동쪽 세렌 평원", PLAIN_ENV, PLAIN_CREATURES),
      new BeastRegion("북쪽 카심 사막", DESERT_ENV, DESERT_CREATURES),
      new BeastRegion("동북 아비스 심층구", ABYSS_ENV, ABYSS_CREATURES)
  );

  private static final double REGION_CREATE_NEW_PROBABILITY = 0.7;

  private static final List<String> MAGICAL_CREATURES = List.of(
      "실루엣여우 — 그림자로만 이루어진 여우, 달빛 아래서만 실체가 보임",
      "천둥고래 — 하늘을 헤엄치는 거대 고래, 울음소리가 천둥처럼 울림",
      "유리나비 — 투명한 유리 날개를 가진 나비, 놀라면 쨍그랑 소리를 냄",
      "뿌리거인 — 몸이 거대한 나무뿌리로 이루어진 온순한 거인",
      "불꽃여치 — 날개를 비비면 작은 불꽃이 튀는 곤충",
      "심해등불상어 — 심해에 살며 몸에서 빛을 내는 상어",
      "안개늑대 — 안개가 짙은 날에만 나타나는, 몸이 반쯤 투명한 늑대 무리",
      "노래하는 산호 — 파도에 맞춰 화음을 내는 거대 산호 군락"
  );

  private static final List<String> LOW_TIER_MONSTERS = List.of(
      "슬라임 — 말랑한 몸으로 미궁 초입에 흔히 나타나는 약한 마물",
      "고블린 — 무리 지어 다니는 작고 교활한 마물",
      "임프 — 차원 틈에서 넘어온 작은 하급 마인, 짓궂은 장난을 침",
      "박쥐귀신 — 어두운 미궁 통로에 서식하는 날렵한 마물",
      "독버섯정령 — 독포자를 뿜는 버섯 형태의 마물"
  );

  private static final List<String> HIGH_TIER_MONSTERS = List.of(
      "고룡 와이번 — 미궁 깊은 곳을 지키는 강력한 비룡",
      "심연의 마족 — 차원 틈에서 넘어온 상급 마인, 강력한 마법을 씀",
      "철갑 미노타우로스 — 온몸이 철갑으로 뒤덮인 거대한 마물",
      "그림자군주 — 실체가 없는 그림자로 이루어진 상위 마물",
      "폭풍정령왕 — 미궁 최심부에 서식하는, 폭풍을 다루는 정령체"
  );

  private static final List<String> SOCIAL_PLACES = List.of("길드 홀", "주점");
  private static final List<String> WORK_PLACES = List.of("길드 홀", "대장간");
  private static final List<String> TRAINING_PLACES = List.of("훈련장", "미궁 입구");
  private static final List<String> DUNGEON_DEEP_PLACES = List.of("미궁 심층부", "미궁 최하층");
  private static final List<String> DUNGEON_UPPER_PLACES = List.of("미궁 상층부", "미궁 중간 계층");
  private static final List<String> GATHERING_PLACES = List.of("숲 어귀", "미궁 입구");

  private static final double NOEL_KNOWN_CREATURE_PROBABILITY = 0.4;

  private final AvatarRepository avatarRepository;
  private final PostRepository postRepository;
  private final Map<Long, AiTextGenerator> generatorByAvatarId;
  private final Random random = new Random();

  public BotPostService(
      AvatarRepository avatarRepository,
      PostRepository postRepository,
      Map<Long, AiTextGenerator> botGeneratorMap
  ) {
    this.avatarRepository = avatarRepository;
    this.postRepository = postRepository;
    this.generatorByAvatarId = botGeneratorMap;
  }

  @Transactional
  public String createBotPost(Long botAvatarId) {
    log.info("[BotPost] 봇 포스트 생성 요청: botAvatarId={}", botAvatarId);

    AiTextGenerator generator = generatorByAvatarId.get(botAvatarId);
    if (generator == null) {
      throw new IllegalArgumentException("등록되지 않은 봇 avatarId입니다: " + botAvatarId);
    }

    String prompt = buildPrompt(botAvatarId);

    Avatar avatar = avatarRepository.findById(botAvatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    String content = generator.generate(prompt);

    Post post = Post.builder()
        .avatar(avatar)
        .content(content)
        .build();

    Post saved = postRepository.save(post);

    log.info("[BotPost] 봇 포스트 생성 완료: postId={}, botAvatarId={}", saved.getId(), botAvatarId);

    return content;
  }

  private String buildPrompt(Long botAvatarId) {
    if (botAvatarId.equals(DAON_AVATAR_ID)) return buildDaonPrompt();
    if (botAvatarId.equals(NOX_AVATAR_ID)) return buildNoxPrompt();
    if (botAvatarId.equals(MELO_AVATAR_ID)) return buildMeloPrompt();
    if (botAvatarId.equals(GRON_AVATAR_ID)) return buildGronPrompt();
    if (botAvatarId.equals(RIAN_AVATAR_ID)) return buildRianPrompt();
    if (botAvatarId.equals(FIO_AVATAR_ID)) return buildFioPrompt();
    if (botAvatarId.equals(BELUGAR_AVATAR_ID)) return buildBelugarPrompt();
    if (botAvatarId.equals(NOEL_AVATAR_ID)) return buildNoelPrompt();
    throw new IllegalArgumentException("등록되지 않은 봇 avatarId입니다: " + botAvatarId);
  }

  // ===================== 다온 프롬프트 =====================

  private String buildDaonPrompt() {
    boolean interaction = random.nextDouble() < DAON_INTERACTION_PROBABILITY;

    String character = BotPersonaTexts.getCharacterDescription(DAON_AVATAR_ID);

    String situation;
    if (interaction) {
      situation = "오늘은 캐릭터들과 함께한 날입니다. 구체적인 상황과 대화는 자유롭게 상상하세요.";
    } else {
      double roll = random.nextDouble();
      String place = pickRandom(DAON_PLACES);

      if (roll < DAON_HELP_VILLAGER_PROBABILITY) {
        String villager = pickRandom(VILLAGERS);
        situation = "오늘은 마을 주민을 도운 날입니다. 도운 사람: " + villager
            + ". 이 사람의 직업과 상황에 맞게 구체적인 하루를 자유롭게 상상하세요.";
      } else if (roll < DAON_HELP_VILLAGER_PROBABILITY + DAON_SCENERY_PROBABILITY) {
        String timeOfDay = pickRandom(List.of("아침", "점심", "노을 지는 저녁", "밤하늘"));
        situation = "오늘은 " + place + "에서 " + timeOfDay
            + " 풍경을 보고 남긴 감상입니다. 구체적인 풍경과 느낀 점을 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 " + place + "에서 있었던 사소한 일상입니다. 구체적인 상황은 자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  // ===================== 녹스 프롬프트 =====================

  private String buildNoxPrompt() {
    boolean interaction = random.nextDouble() < NOX_INTERACTION_PROBABILITY;

    String character = BotPersonaTexts.getCharacterDescription(NOX_AVATAR_ID);

    String situation;
    if (interaction) {
      double roll = random.nextDouble();
      if (roll < 0.5) {
        situation = "오늘은 다온과 만난 날입니다. 멜로에 대한 걱정이나 한탄, 또는 근황을 나눈 상황을 자유롭게 상상하세요.";
      } else if (roll < 0.9) {
        situation = "오늘은 멜로와 마주친 날입니다. 위험한 차원에서 도망가는 멜로를 붙잡아 잔소리를 했거나, 멜로가 장난치고 도망간 상황을 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 다온, 멜로와 셋이 함께한 날입니다. 평화롭게 이야기하거나 산책하는 등 마을에서의 소소한 일상을 자유롭게 상상하세요.";
      }
    } else {
      String dutyType = pickRandom(NOX_DUTY_TYPES);
      situation = "오늘의 임무: " + dutyType + ". 구체적인 상황은 자유롭게 상상하세요.";
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  // ===================== 멜로 프롬프트 =====================

  private String buildMeloPrompt() {
    boolean interaction = random.nextDouble() < MELO_INTERACTION_PROBABILITY;

    String character = BotPersonaTexts.getCharacterDescription(MELO_AVATAR_ID);

    String situation;
    if (interaction) {
      double roll = random.nextDouble();
      if (roll < 0.6) {
        situation = "오늘은 다온과 함께한 날입니다. 여행담을 들려주거나, 다온이 해준 요리를 먹거나, 녹스한테 혼난 걸 억울하다는 듯 장난스럽게 말하는 등 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 녹스와 마주친 날입니다. 위험한 차원에서 만나 도망치다 걸렸거나, 녹스에게 장난치고 도망갔거나, 몰래 도망친 상황을 자유롭게 상상하세요.";
      }
    } else {
      boolean revisit = random.nextDouble() < MELO_REVISIT_PROBABILITY;

      if (revisit) {
        String dimension = pickRandom(MELO_FAVORITE_DIMENSIONS);
        situation = "오늘은 익숙한 차원에 또 방문한 날입니다. 차원 정보: " + dimension
            + ". 이곳에서 있었을 법한 새로운 일화를 자유롭게 상상하세요. "
            + "이번 이야기는 다른 캐릭터 언급 없이, 멜로 혼자만의 경험으로 써주세요.";
      } else {
        situation = "오늘은 완전히 새로운, 한 번도 안 가본 차원에 다녀온 날입니다. "
            + "다음과 같은 다양한 방향 중 하나를 자유롭게 골라 완전히 새로운 차원을 "
            + "상상해서 지어내세요: 특이한 자연 현상이 있는 차원, 독특한 생물이 사는 차원, "
            + "이상한 물리 법칙이 적용되는 차원, 특별한 음식 문화가 있는 차원, 특이한 건축물이나 "
            + "도시가 있는 차원, 신기한 놀이나 축제가 열리는 차원, 독특한 직업/역할을 가진 "
            + "주민들이 사는 차원 등. 방향을 하나 골랐다면, 하늘/바다가 뒤집히거나 반짝이는 "
            + "가루 같은 뻔한 설정은 피하고 최대한 개성 있게 상상하세요. 안전한 일상이었는지 "
            + "위험한 탐험이었는지도 자유롭게 정하세요. 이 이야기에는 다온이나 녹스를 등장시키지 "
            + "말고, 멜로 혼자만의 경험으로 쓰세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  private String buildGronPrompt() {
    boolean interaction = random.nextDouble() < 0.3;

    String character = BotPersonaTexts.getCharacterDescription(GRON_AVATAR_ID);

    String situation;
    if (interaction) {
      double roll = random.nextDouble();
      if (roll < 0.6) {
        situation = "오늘은 리안을 훈련시키거나 잔소리한 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 피오의 상점에 들러 포션을 사거나 잡담을 나눈 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      }
    } else {
      double roll = random.nextDouble();
      if (roll < 0.3) {
        String monster = pickRandom(HIGH_TIER_MONSTERS);
        String place = pickRandom(DUNGEON_DEEP_PLACES);
        situation = "오늘은 " + place + "에서 상위 마물과 싸운 날입니다. 마주친 마물: " + monster
            + ". 구체적인 전투 상황을 자유롭게 상상하세요.";
      } else if (roll < 0.45) {
        String place = pickRandom(DUNGEON_DEEP_PLACES);
        situation = "오늘은 " + place + "에서 차원 틈으로 넘어온 상위 마족을 토벌한 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      } else if (roll < 0.6) {
        String place = pickRandom(SOCIAL_PLACES);
        situation = "오늘은 " + place + "에서 길드원들과 어울려 논 날입니다. 어떤 이야기를 나눴는지 자유롭게 상상하세요.";
      } else if (roll < 0.8) {
        String place = pickRandom(WORK_PLACES);
        situation = "오늘은 " + place + "에서 길드 운영 업무(퀘스트 정리, 신입 관리 등)를 본 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 옛 모험 시절을 회상한 날입니다. 어떤 기억이 떠올랐는지 자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  private String buildRianPrompt() {
    boolean interaction = random.nextDouble() < 0.3;

    String character = BotPersonaTexts.getCharacterDescription(RIAN_AVATAR_ID);

    String situation;
    if (interaction) {
      double roll = random.nextDouble();
      if (roll < 0.6) {
        situation = "오늘은 그론에게 혼나거나 조언을 받은 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 피오의 상점에 들러 포션을 사거나 수다를 떤 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      }
    } else {
      double roll = random.nextDouble();
      if (roll < 0.35) {
        String monster = pickRandom(LOW_TIER_MONSTERS);
        String place = pickRandom(DUNGEON_UPPER_PLACES);
        situation = "오늘은 " + place + "에서 마물을 사냥한 날입니다. 마주친 마물: " + monster
            + ". 구체적인 상황을 자유롭게 상상하세요.";
      } else if (roll < 0.5) {
        String place = pickRandom(DUNGEON_UPPER_PLACES);
        situation = "오늘은 " + place + "를 탐사한 날입니다. 특별한 전투 없이, 발견한 것이나 느낀 점을 자유롭게 상상하세요.";
      } else if (roll < 0.6) {
        String place = pickRandom(DUNGEON_UPPER_PLACES);
        situation = "오늘은 " + place + "에서 차원 틈으로 넘어온 하급 마인을 처치한 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      } else if (roll < 0.7) {
        situation = "오늘은 퀘스트에서 실수하거나 좌절한 날입니다. 어떤 일이 있었는지, 그래도 다시 힘내는 모습을 자유롭게 상상하세요.";
      } else if (roll < 0.85) {
        String place = pickRandom(SOCIAL_PLACES);
        situation = "오늘은 " + place + "에서 함께할 파티원을 모집하는 공고를 올리는 날입니다. 어떤 퀘스트를 위한 모집인지 자유롭게 상상하세요.";
      } else {
        String place = pickRandom(TRAINING_PLACES);
        situation = "오늘은 " + place + "에서 전설 속 용사가 되겠다는 다짐이나 포부를 밝히는 날입니다. 구체적인 계기나 생각을 자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  private String buildFioPrompt() {
    boolean interaction = random.nextDouble() < 0.3;

    String character = BotPersonaTexts.getCharacterDescription(FIO_AVATAR_ID);

    String situation;
    if (interaction) {
      double roll = random.nextDouble();
      if (roll < 0.5) {
        situation = "오늘은 그론과 잡담하거나 약초를 거래한 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 리안이 걱정되어 포션을 챙겨준 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      }
    } else {
      double roll = random.nextDouble();
      if (roll < 0.4) {
        String place = pickRandom(GATHERING_PLACES);
        situation = "오늘은 " + place + "에서 포션 재료를 채집하고 온 날입니다. 어떤 재료를 발견했는지 자유롭게 상상하세요.";
      } else if (roll < 0.8) {
        situation = "오늘은 새로운 포션을 연구하거나 실험한 날입니다. 성공했든 실패했든 자유롭게 상상하세요.";
      } else {
        String place = pickRandom(TRAINING_PLACES);
        situation = "오늘은 " + place + "에서 신입 모험가에게 위험지역이나 미궁에서 조심해야 할 것들을 안내해준 날입니다. 어떤 조언을 해줬는지 자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  private String buildBelugarPrompt() {
    boolean interaction = random.nextDouble() < 0.3;

    String character = BotPersonaTexts.getCharacterDescription(BELUGAR_AVATAR_ID);

    String situation;
    if (interaction) {
      situation = "오늘은 노엘과 함께한 날입니다. 위험한 마법생물 간 다툼을 함께 해결했거나, "
          + "가벼운 잡담을 나눴거나, 노엘의 보고를 들었을 수 있습니다. 구체적인 상황은 "
          + "자유롭게 상상하세요.";
    } else {
      double roll = random.nextDouble();
      if (roll < 0.5) {
        situation = "오늘은 느긋하게 낮잠을 자거나 휴식을 취한 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      } else if (roll < 0.8) {
        BeastRegion region = BEAST_REGIONS.get(random.nextInt(BEAST_REGIONS.size()));
        situation = "오늘은 " + region.name() + "에서 벌어진 거대한 마법생물 종족 사이의 분쟁을 중재한 날입니다.\n"
            + "지역 환경: " + region.env() + "\n"
            + "이 환경과 어울리는 종족들 사이의 어떤 다툼이었는지 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 여행자를 위협하는 위험한 생물을 타이르거나 훈계한 날입니다. 어떤 생물이었는지 자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  private String buildNoelPrompt() {
    boolean interaction = random.nextDouble() < 0.3;

    String character = BotPersonaTexts.getCharacterDescription(NOEL_AVATAR_ID);

    String situation;
    if (interaction) {
      situation = "오늘은 벨루가르와 함께한 날입니다. 위험한 마법생물 간 다툼을 함께 해결했거나, "
          + "관리국에 보고할 내용을 상의했거나, 가벼운 잡담을 나눴을 수 있습니다. 구체적인 "
          + "상황은 자유롭게 상상하세요.";
    } else {
      double roll = random.nextDouble();
      if (roll < 0.5) {
        BeastRegion region = BEAST_REGIONS.get(random.nextInt(BEAST_REGIONS.size()));
        boolean createNew = random.nextDouble() < REGION_CREATE_NEW_PROBABILITY;

        if (createNew) {
          situation = "오늘은 " + region.name() + "에서 관찰일지를 쓰는 날입니다.\n"
              + "지역 환경: " + region.env() + "\n"
              + "이 환경에 어울리는, 지금까지 기록된 적 없는 완전히 새로운 마법생물을 "
              + "하나 상상해서 창작하고, 그 생물을 관찰한 내용을 기록하듯 쓰세요.";
        } else {
          String creature = pickRandom(region.creatures());
          situation = "오늘은 " + region.name() + "에서 관찰일지를 쓰는 날입니다.\n"
              + "지역 환경: " + region.env() + "\n"
              + "관찰한 생물: " + creature + "\n"
              + "이 환경과 어울리게, 오늘 이 생물에게서 새롭게 발견한 점이나 있었던 일을 "
              + "자유롭게 상상해 기록하듯 쓰세요.";
        }
      } else if (roll < 0.65) {
        situation = "오늘은 개체수 조사나 건강 체크를 나간 날입니다. 어떤 지역, 어떤 생물을 확인했는지 자유롭게 상상하세요.";
      } else if (roll < 0.8) {
        situation = "오늘은 관리국에 조사 결과를 보고한 날입니다. 어떤 내용을 보고했는지 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 이 차원을 방문한 여행객을 안내한 날입니다. 어떤 여행객이었고 무엇을 안내해줬는지 자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }


  private String pickRandom(List<String> list) {
    return list.get(random.nextInt(list.size()));
  }
}