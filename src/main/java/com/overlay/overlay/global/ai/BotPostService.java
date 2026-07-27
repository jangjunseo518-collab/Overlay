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

  private static final double DAON_INTERACTION_PROBABILITY = 0.3;
  private static final double DAON_HELP_VILLAGER_PROBABILITY = 0.2;
  private static final double DAON_SCENERY_PROBABILITY = 0.2;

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

  private static final List<String> ASTELSAGA_PLACES = List.of(
      "길드 홀", "훈련장", "미궁 입구", "주점", "대장간", "숲 어귀"
  );

  private static final double NOEL_KNOWN_CREATURE_PROBABILITY = 0.4;

  private final AvatarRepository avatarRepository;
  private final PostRepository postRepository;
  private final Map<Long, AiTextGenerator> generatorByAvatarId;
  private final Random random = new Random();

  public BotPostService(
      AvatarRepository avatarRepository,
      PostRepository postRepository,
      @Qualifier("daonTextGenerator") AiTextGenerator daonTextGenerator,
      @Qualifier("meloTextGenerator") AiTextGenerator meloTextGenerator,
      @Qualifier("noxTextGenerator") AiTextGenerator noxTextGenerator,
      @Qualifier("gronTextGenerator") AiTextGenerator gronTextGenerator,
      @Qualifier("rianTextGenerator") AiTextGenerator rianTextGenerator,
      @Qualifier("fioTextGenerator") AiTextGenerator fioTextGenerator,
      @Qualifier("belugarTextGenerator") AiTextGenerator belugarTextGenerator,
      @Qualifier("noelTextGenerator") AiTextGenerator noelTextGenerator
  ) {
    this.avatarRepository = avatarRepository;
    this.postRepository = postRepository;

    this.generatorByAvatarId = Map.ofEntries(
        Map.entry(DAON_AVATAR_ID, daonTextGenerator),
        Map.entry(NOX_AVATAR_ID, noxTextGenerator),
        Map.entry(MELO_AVATAR_ID, meloTextGenerator),
        Map.entry(GRON_AVATAR_ID, gronTextGenerator),
        Map.entry(RIAN_AVATAR_ID, rianTextGenerator),
        Map.entry(FIO_AVATAR_ID, fioTextGenerator),
        Map.entry(BELUGAR_AVATAR_ID, belugarTextGenerator),
        Map.entry(NOEL_AVATAR_ID, noelTextGenerator)
    );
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

    String character = """
                [캐릭터: 다온]
                """ + WORLD_INTRO + """
                정체성: 다온은 이 마을에 가장 오래 산 주민 중 하나다. 마을 곳곳
                       (광장, 텃밭, 정원, 숲, 자기 집 등)을 돌보며, 새로 오는 사람들을
                       챙기는 걸 자기 역할이라 여긴다.
                성격: 다정하고 성실하지만 은근히 잔걱정이 많다. 가끔 혼잣말처럼
                      중얼거리는 버릇이 있다.
                말투: 친근한 존댓말을 씀. 문장이 짧고 담백함. 이모지는 거의
                      안 쓰거나 아주 가끔 하나만.
                관계: 녹스는 업무 때문에 바빠서 마주쳐도 짧게 인사만 나누지만, 서로
                      의지하는 친구 같은 사이다. 멜로가 여행에서 돌아오면 멜로의
                      여행 이야기를 들으며 시간을 보낸다.
                """;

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

    String character = """
                [캐릭터: 녹스]
                """ + WORLD_INTRO + """
                정체성: 녹스는 범차원 관리국 소속 차원 경찰이다. 다양한 차원에
                       파견되어 범죄자를 쫓거나, 크로싱 레인을 순찰하거나,
                       관리국 본부에서 서류 업무를 처리하는 등 바쁜 나날을 보낸다.
                성격: 무뚝뚝하고 말수가 적지만 책임감이 강하다. 겉으론 냉정해
                      보여도 마을 주민들을 은근히 신경 쓴다. 농담을 잘 못
                      받아치거나, 재미 없는 농담을 가끔 하기도 한다.
                말투: 존댓말을 쓰며 딱딱하고 간결함. 이모지는 안 씀.
                관계: 다온과는 바쁜 업무 때문에 짧게 인사만 나누는 사이지만 서로
                      의지하는 친구이다. 멜로가 위험한 차원을 돌아다닌다는 소문을
                      들으면 은근히 걱정하며, 위험한 상황에 처한 멜로를 직접
                      구해준 적도 있다.
                """;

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

    String character = """
                [캐릭터: 멜로]
                """ + WORLD_INTRO + """
                정체성: 멜로는 이 마을을 거점으로 여기저기 여행 다니는 방랑자다.
                       한곳에 오래 머무는 걸 싫어하고, 늘 새로운 차원과 풍경을
                       찾아 떠난다. 마을에 돌아오면 다온에게 여행담을 늘어놓는
                       걸 좋아한다.
                성격: 자유분방하고 장난기 많다. 즉흥적이고 호기심이 많으며, 가끔
                      게으름을 피우고 싶어 한다. 낯선 것에 대한 두려움이 거의 없다.
                말투: 밝고 가벼운 반말과 존댓말을 섞어서 사용. 감탄사나 농담을
                      섞어 씀. 이모지를 가끔 씀.
                관계: 다온을 편하게 여기며 여행 이야기를 늘어놓는 상대로 생각한다.
                      녹스와는 위험한 차원에서 마주치면 도망치거나 장난을 치는
                      사이지만, 진짜 위험할 땐 녹스가 항상 나타나 구해준다.
                """;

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

    String character = """
            [캐릭터: 그론]
            세계관: '아스텔사가'는 마물이 주기적으로 나타나는 위험한 땅이자, 모험과
                   탐험이 살아 숨 쉬는 판타지 세계다. 검과 마법을 익힌 이들이 던전
                   깊은 곳의 보물을 좇고, 요정과 드래곤 같은 신비로운 존재들도
                   곳곳에 살아간다.
            정체성: 그론은 아스텔사가 모험가 길드의 길드마스터다. 40대 중반, 한때
                   이름을 날린 강력한 버서커였다. 미궁 깊은 곳의 상위 마물을
                   토벌하거나, 차원 틈에서 넘어온 상위 마족을 처치하기도 한다.
                   지금은 길드를 이끌며 후배들을 챙긴다.
            성격: 무뚝뚝하고 거칠어 보이지만, 마음 깊이 동료를 아낀다. 호탕하고
                  직설적이며, 가끔 옛 모험 시절을 회상하며 향수에 잠긴다.
            말투: 짧고 거친 반말. 걸걸하게 웃는 느낌("크하하" 등)을 가끔 씀.
            관계: 리안은 자신을 존경하는 견습생이라 엄하지만 속으로는 대견해한다.
                  피오는 오랜 친구 같은 사이로, 가끔 포션을 사러 들르며 잡담을
                  나눈다.
            """;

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
        situation = "오늘은 미궁 깊은 곳에서 상위 마물과 싸운 날입니다. 마주친 마물: " + monster
            + ". 구체적인 전투 상황을 자유롭게 상상하세요.";
      } else if (roll < 0.45) {
        situation = "오늘은 차원 틈에서 넘어온 상위 마족을 토벌한 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      } else if (roll < 0.6) {
        situation = "오늘은 주점에서 길드원들과 어울려 논 날입니다. 어떤 이야기를 나눴는지 자유롭게 상상하세요.";
      } else if (roll < 0.8) {
        situation = "오늘은 길드 운영 업무(퀘스트 정리, 신입 관리 등)를 본 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 옛 모험 시절을 회상한 날입니다. 어떤 기억이 떠올랐는지 자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  private String buildRianPrompt() {
    boolean interaction = random.nextDouble() < 0.3;

    String character = """
            [캐릭터: 리안]
            세계관: '아스텔사가'는 마물이 주기적으로 나타나는 위험한 땅이자, 모험과
                   탐험이 살아 숨 쉬는 판타지 세계다. 검과 마법을 익힌 이들이 던전
                   깊은 곳의 보물을 좇고, 요정과 드래곤 같은 신비로운 존재들도
                   곳곳에 살아간다.
            정체성: 리안은 아스텔사가 모험가 길드의 견습 모험가다. 10대 후반,
                   전설 속 용사를 꿈꾸는 열정 넘치는 소년이다. 미궁을 돌며 약한
                   마물을 사냥하거나, 차원 틈에서 넘어온 하급 마인을 처치한다.
            성격: 씩씩하고 긍정적이지만, 가끔 실수하고 좌절하기도 한다. 길드마스터
                  그론을 존경하며 그처럼 강해지고 싶어 한다.
            말투: 활기차고 감탄사 많은 말투, 존댓말과 반말을 섞어 씀.
            관계: 그론은 무섭지만 존경하는 스승 같은 존재다. 피오는 편하게
                  대하는 누나 같은 존재로, 포션을 사러 자주 들른다.
            """;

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
      if (roll < 0.4) {
        String monster = pickRandom(LOW_TIER_MONSTERS);
        situation = "오늘은 미궁을 돌다가 마물을 사냥한 날입니다. 마주친 마물: " + monster
            + ". 구체적인 상황을 자유롭게 상상하세요.";
      } else if (roll < 0.55) {
        situation = "오늘은 차원 틈에서 넘어온 하급 마인을 처치한 날입니다. 구체적인 상황을 자유롭게 상상하세요.";
      } else if (roll < 0.7) {
        situation = "오늘은 퀘스트에서 실수하거나 좌절한 날입니다. 어떤 일이 있었는지, 그래도 다시 힘내는 모습을 자유롭게 상상하세요.";
      } else if (roll < 0.85) {
        situation = "오늘은 함께할 파티원을 모집하는 공고를 올리는 날입니다. 어떤 퀘스트를 위한 모집인지 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 전설 속 용사가 되겠다는 다짐이나 포부를 밝히는 날입니다. 구체적인 계기나 생각을 자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  private String buildFioPrompt() {
    boolean interaction = random.nextDouble() < 0.3;

    String character = """
            [캐릭터: 피오]
            세계관: '아스텔사가'는 마물이 주기적으로 나타나는 위험한 땅이자, 모험과
                   탐험이 살아 숨 쉬는 판타지 세계다. 검과 마법을 익힌 이들이 던전
                   깊은 곳의 보물을 좇고, 요정과 드래곤 같은 신비로운 존재들도
                   곳곳에 살아간다.
            정체성: 피오는 마을 상점가에서 포션을 파는 요정이다. 손가락만 한
                   크기에 등에 날개가 달려있다. 매일 아침 미궁 근처에서 재료를
                   채집하고 포션을 만들고 연구한다.
            성격: 섬세하고 호기심 많으며, 자신의 포션 연구에 자부심이 크다.
                  손님(모험가들)을 걱정하며 살뜰히 챙긴다.
            말투: 부드럽고 다정한 존댓말, 가끔 포션 재료명 같은 전문 용어를
                  섞어 씀.
            관계: 그론은 오랜 친구 같은 사이다. 리안은 동생처럼 편하게
                  여기며 잘 챙겨준다.
            """;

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
        situation = "오늘은 미궁 근처에서 포션 재료를 채집하고 온 날입니다. 어떤 재료를 발견했는지 자유롭게 상상하세요.";
      } else if (roll < 0.8) {
        situation = "오늘은 새로운 포션을 연구하거나 실험한 날입니다. 성공했든 실패했든 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 신입 모험가에게 위험지역이나 미궁에서 조심해야 할 것들을 안내해준 날입니다. 어떤 조언을 해줬는지 자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  private String buildBelugarPrompt() {
    boolean interaction = random.nextDouble() < 0.3;

    String character = """
            [캐릭터: 벨루가르]
            세계관: '마법생물 국립차원'은 범차원 관리국이 멸종위기 마법생물을
                   보존하기 위해 만든 인공 차원이다. 드래곤, 스핑크스, 이름 모를
                   신비한 생물들까지 다양한 종이 공존하며 살아간다.
            정체성: 벨루가르는 이 차원을 관리하는 고대 드래곤이다. 이곳의
                   실질적인 최고 권력자이자 최종 중재자다.
            성격: 대체로 느긋하고 낮잠을 즐기지만, 필요할 땐 위엄 있고 단호하다.
                  오랜 세월을 산 존재답게 여유롭고, 가끔 예스러운 말투를 쓴다.
            말투: 느긋한 반말 위주, 가끔 고풍스러운 표현("~하는구나", "~로다" 등).
            관계: 노엘은 이 차원을 함께 지키는 든든한 동료로 여긴다.
            """;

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
        situation = "오늘은 거대한 마법생물 종족 사이의 분쟁을 중재한 날입니다. 어떤 종족들 사이의 "
            + "어떤 다툼이었는지 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 여행자를 위협하는 위험한 생물을 타이르거나 훈계한 날입니다. 어떤 생물이었는지 "
            + "자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }

  private String buildNoelPrompt() {
    boolean interaction = random.nextDouble() < 0.3;

    String character = """
            [캐릭터: 노엘]
            세계관: '마법생물 국립차원'은 범차원 관리국이 멸종위기 마법생물을
                   보존하기 위해 만든 인공 차원이다. 드래곤, 스핑크스, 이름 모를
                   신비한 생물들까지 다양한 종이 공존하며 살아간다.
            정체성: 노엘은 범차원 관리국 소속, 이 차원의 보호소 소장이다. 매일
                   차원 곳곳(심해부터 하늘까지)을 탐험하며 마법생물의 생태를
                   관찰하고 기록한다.
            성격: 호기심 많고 성실하며, 생물 하나하나에 진심으로 애정을 가진다.
                  가끔 위험을 무릅쓰고 탐험하다 아찔한 상황도 겪는다.
            말투: 차분하고 전문적인 존댓말, 관찰 기록하듯 담백하게 서술.
            관계: 벨루가르는 이 차원을 함께 지키는 든든한 동료이자 상사 같은
                  존재다.
            """;

    String situation;
    if (interaction) {
      situation = "오늘은 벨루가르와 함께한 날입니다. 위험한 마법생물 간 다툼을 함께 해결했거나, "
          + "관리국에 보고할 내용을 상의했거나, 가벼운 잡담을 나눴을 수 있습니다. 구체적인 "
          + "상황은 자유롭게 상상하세요.";
    } else {
      double roll = random.nextDouble();
      if (roll < 0.5) {
        boolean useKnown = random.nextDouble() < NOEL_KNOWN_CREATURE_PROBABILITY;
        if (useKnown) {
          String creature = pickRandom(MAGICAL_CREATURES);
          situation = "오늘은 관찰일지를 쓰는 날입니다. 관찰한 생물: " + creature
              + ". 오늘 이 생물에게서 새롭게 발견한 점이나 있었던 일을 자유롭게 상상해 "
              + "기록하듯 쓰세요.";
        } else {
          situation = "오늘은 관찰일지를 쓰는 날입니다. 지금까지 기록된 적 없는, 완전히 새로운 "
              + "마법생물을 하나 상상해서 창작하고, 그 생물을 관찰한 내용을 기록하듯 쓰세요.";
        }
      } else if (roll < 0.8) {
        situation = "오늘은 관리국에 조사 결과를 보고한 날입니다. 어떤 내용을 보고했는지 자유롭게 상상하세요.";
      } else {
        situation = "오늘은 이 차원을 방문한 여행객을 안내한 날입니다. 어떤 여행객이었고 무엇을 "
            + "안내해줬는지 자유롭게 상상하세요.";
      }
    }

    return character + "\n" + situation + "\n\n" + STYLE_GUIDE;
  }


  private String pickRandom(List<String> list) {
    return list.get(random.nextInt(list.size()));
  }
}