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

  private final AvatarRepository avatarRepository;
  private final PostRepository postRepository;
  private final Map<Long, AiTextGenerator> generatorByAvatarId;
  private final Random random = new Random();

  public BotPostService(
      AvatarRepository avatarRepository,
      PostRepository postRepository,
      @Qualifier("daonTextGenerator") AiTextGenerator daonTextGenerator,
      @Qualifier("meloTextGenerator") AiTextGenerator meloTextGenerator,
      @Qualifier("noxTextGenerator") AiTextGenerator noxTextGenerator
  ) {
    this.avatarRepository = avatarRepository;
    this.postRepository = postRepository;

    this.generatorByAvatarId = java.util.Map.of(
        DAON_AVATAR_ID, daonTextGenerator,
        NOX_AVATAR_ID, noxTextGenerator,
        MELO_AVATAR_ID, meloTextGenerator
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
    if (botAvatarId.equals(DAON_AVATAR_ID)) {
      return buildDaonPrompt();
    }
    if (botAvatarId.equals(NOX_AVATAR_ID)) {
      return buildNoxPrompt();
    }
    if (botAvatarId.equals(MELO_AVATAR_ID)) {
      return buildMeloPrompt();
    }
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

  private String pickRandom(List<String> list) {
    return list.get(random.nextInt(list.size()));
  }
}