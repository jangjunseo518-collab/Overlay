package com.overlay.overlay.global.ai;

import static com.overlay.overlay.global.ai.BotWorldLore.*;

import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.global.ai.BotMentionService.Target;
import com.overlay.overlay.global.ai.BotWorldLore.BeastRegion;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.post.entity.Post;
import com.overlay.overlay.post.repository.PostRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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

  private static final String STYLE_GUIDE = """
            지침: 위 내용을 바탕으로, 실제 SNS에 남길 법한 짧은 글을 2~5문장으로
                  쓰세요. "오늘", "방금", "금일" 같은 시간 표현으로 문장을 시작하지
                  마세요. 대신 상황 묘사, 혼잣말, 감상, 대화체 등 다양한 방식으로
                  자연스럽게 시작하세요. 설명이나 캐릭터 소개 없이, 게시물 본문만
                  출력하세요.
            """;

  // ===================== 다온 =====================

  private static final double DAON_INTERACTION_PROBABILITY = 0.15;
  private static final double DAON_HELP_VILLAGER_PROBABILITY = 0.35;
  private static final double DAON_SCENERY_PROBABILITY = 0.3;

  // ===================== 녹스 =====================

  private static final double NOX_INTERACTION_PROBABILITY = 0.3;

  // ===================== 멜로 =====================

  private static final double MELO_INTERACTION_PROBABILITY = 0.3;
  private static final double MELO_REVISIT_PROBABILITY = 0.2;

  private static final double REGION_CREATE_NEW_PROBABILITY = 0.7;

  //=====================

  private final AvatarRepository avatarRepository;
  private final PostRepository postRepository;
  private final Map<Long, AiTextGenerator> generatorByAvatarId;
  private final BotMentionService botMentionService;
  private final Random random = new Random();

  public BotPostService(
      AvatarRepository avatarRepository,
      PostRepository postRepository,
      Map<Long, AiTextGenerator> botGeneratorMap,
      BotMentionService botMentionService
  ) {
    this.avatarRepository = avatarRepository;
    this.postRepository = postRepository;
    this.generatorByAvatarId = botGeneratorMap;
    this.botMentionService = botMentionService;
  }

  @Transactional
  public String createBotPost(Long botAvatarId) {
    log.info("[BotPost] 봇 포스트 생성 요청: botAvatarId={}", botAvatarId);

    AiTextGenerator generator = generatorByAvatarId.get(botAvatarId);
    if (generator == null) {
      throw new IllegalArgumentException("등록되지 않은 봇 avatarId입니다: " + botAvatarId);
    }

    String prompt = buildPrompt(botAvatarId);

    // 호감도가 높은 사람을 가끔 글에서 언급한다
    Optional<Target> mention = botMentionService.pickTarget(botAvatarId);
    if (mention.isPresent()) {
      prompt += AffinityPrompts.mentionSection(
          mention.get().name(), mention.get().note(), mention.get().profileContext());
    }

    Avatar avatar = avatarRepository.findById(botAvatarId)
        .orElseThrow(() -> new CustomException(ErrorCode.AVATAR_NOT_FOUND));

    String content = generator.generate(prompt);

    Post post = Post.builder()
        .avatar(avatar)
        .content(content)
        .build();

    Post saved = postRepository.save(post);
    mention.ifPresent(t -> botMentionService.markMentioned(t.avatarId(), botAvatarId));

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