package com.overlay.overlay.game.core.content.load;

import static com.overlay.overlay.game.core.content.load.ContentTestYaml.VALID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ContentValidationTest {

  private List<String> errorsOf(String yaml) {
    ContentParser parser = new ContentParser();
    parser.addFile("test.yaml", ContentYamlReader.read(yaml));
    List<String> errors = new ArrayList<>(parser.errors());
    if (errors.isEmpty()) {
      errors.addAll(ContentValidator.validate(parser.build()));
    }
    return errors;
  }

  private void assertHasError(String yaml, String part) {
    assertThat(errorsOf(yaml)).anyMatch(e -> e.contains(part));
  }

  @Test
  void 올바른_콘텐츠는_오류가_없다() {
    assertThat(errorsOf(VALID)).isEmpty();
  }

  @Test
  void 기본값이_채워진다() {
    ContentParser parser = new ContentParser();
    parser.addFile("test.yaml", ContentYamlReader.read(VALID));
    ContentSet set = parser.build();

    assertThat(set.areas().get(0).stageMoveAp()).isEqualTo(1);
    assertThat(set.links().get(0).twoWay()).isTrue();
    assertThat(set.links().get(0).ap()).isEqualTo(0);
    assertThat(set.entries().get(0).attributes()).containsEntry("hp", 12);
  }

  @Test
  void 오타난_항목_이름은_오류() {
    assertHasError(VALID.replace("code: TS, name", "codee: TS, name"), "알 수 없는 항목");
  }

  @Test
  void 문자열_자리에_yes나_숫자가_오면_오류() {
    assertHasError(VALID.replace("name: 갑", "name: yes"), "문자열이어야");
  }

  @Test
  void 정수_자리에_문자가_오면_오류() {
    assertHasError(VALID.replace("order: 1}\nweather_profiles", "order: abc}\nweather_profiles"),
        "정수");
  }

  @Test
  void zone이_없으면_오류() {
    assertHasError(VALID.replace("zone: {code: TS, name: 테스트}\n", ""), "zone 정의가 없음");
  }

  @Test
  void 세계관_접두어가_다르면_오류() {
    assertHasError(VALID.replace("TS_GOBLIN", "XX_GOBLIN"), "TS_ 로 시작");
  }

  @Test
  void 장소_code가_중복되면_오류() {
    assertHasError(VALID.replace("TS_TAVERN, name: 주점", "TS_TOWN, name: 주점"), "code 가 중복");
  }

  @Test
  void 같은_구역에서_단계_순서가_중복되면_오류() {
    assertHasError(VALID.replace("{code: TS_LAB_S2, order: 20,", "{code: TS_LAB_S2, order: 10,"),
        "순서 10 가 중복");
  }

  @Test
  void 깊은_단계의_입장_레벨이_더_낮으면_오류() {
    assertHasError(VALID.replace("{code: TS_LAB_S1, order: 10, name: 상층, min_level: 1,",
        "{code: TS_LAB_S1, order: 10, name: 상층, min_level: 20,"), "더 깊은 단계");
  }

  @Test
  void 입장_레벨이_1보다_작으면_오류() {
    assertHasError(VALID.replace("min_level: 8, description: 중간이다",
        "min_level: 0, description: 중간이다"), "min_level");
  }

  @Test
  void 존재하지_않는_장소로_연결하면_오류() {
    assertHasError(VALID.replace("to: TS_TAVERN}", "to: TS_NOWHERE}"), "존재하지 않는 장소");
  }

  @Test
  void 양방향_경로와_반대_경로를_또_적으면_중복_오류() {
    assertHasError(VALID.replace("{from: TS_TOWN, to: TS_TAVERN}",
        "{from: TS_TOWN, to: TS_TAVERN}\n  - {from: TS_TAVERN, to: TS_TOWN}"), "중복");
  }

  @Test
  void 돌아다니는_NPC에_후보_장소가_없으면_오류() {
    assertHasError(VALID.replace("mobility: STATIONARY", "mobility: ROAMING"), "ROAMING NPC");
  }

  @Test
  void 고정_NPC에_후보_장소가_있으면_오류() {
    assertHasError(VALID.replace("mobility: ROAMING", "mobility: STATIONARY"),
        "STATIONARY NPC");
  }

  @Test
  void 정의되지_않은_도감_분류는_오류() {
    assertHasError(VALID.replace("category: TS_MONSTER", "category: TS_NOPE"), "도감 분류");
  }

  @Test
  void 장소_종류에_STAGE나_모르는_값은_오류() {
    assertHasError(VALID.replace("kind: TOWN", "kind: STAGE"), "STAGE");
    assertHasError(VALID.replace("kind: TOWN", "kind: CASTLE"), "TOWN, BUILDING, WILD");
  }

  @Test
  void attributes가_너무_길면_오류() {
    String big = "x".repeat(4100);
    assertHasError(VALID.replace("attributes: {hp: 12, drops: [TS_POTION]}",
        "attributes: {note: " + big + "}"), "attributes");
  }

  @Test
  void 여러_파일에_zone이_두_번_나오면_오류() {
    ContentParser parser = new ContentParser();
    parser.addFile("a.yaml", ContentYamlReader.read("zone: {code: TS, name: a}\n"));
    parser.addFile("b.yaml", ContentYamlReader.read("zone: {code: TS, name: b}\n"));

    assertThat(parser.errors()).anyMatch(e -> e.contains("여러 파일"));
  }

  @Test
  void 같은_키를_두_번_쓰면_읽는_단계에서_예외() {
    assertThatThrownBy(() -> ContentYamlReader.read("zone: 1\nzone: 2\n"))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void 존재하지_않는_날씨_프로필을_가리키면_오류() {
    assertHasError(VALID.replace("weather: TS_WEATHER_CITY", "weather: TS_WEATHER_NOPE"),
        "날씨 프로필");
  }

  @Test
  void 보이는_계절에_규칙이_없으면_오류() {
    assertHasError(VALID.replace("seasons: [WINTER]", "seasons: [SPRING]"), "WINTER");
  }

  @Test
  void 같은_계절의_규칙이_두_번이면_오류() {
    assertHasError(VALID.replace("seasons: [WINTER]", "seasons: [SUMMER]"), "중복");
  }

  @Test
  void 날씨_가중치가_1보다_작으면_오류() {
    assertHasError(VALID.replace("CLEAR: 60", "CLEAR: 0"), "1 이상");
  }

  @Test
  void 모르는_날씨_종류나_계절은_오류() {
    assertHasError(VALID.replace("RAIN: 40", "HAIL: 40"), "HAIL");
    assertHasError(VALID.replace("[SPRING, SUMMER, AUTUMN], weights: {CLEAR: 60",
        "[SPRING, SUMMER, FALL], weights: {CLEAR: 60"), "FALL");
  }

  @Test
  void 계절을_자기_자신으로_바꿔_보이게_하면_오류() {
    assertHasError(VALID.replace("season_remap: {WINTER: SUMMER}",
        "season_remap: {WINTER: WINTER}"), "자기 자신");
  }

  @Test
  void 날씨_프로필_code가_중복되면_오류() {
    assertHasError(VALID.replace("code: TS_WEATHER_FOREST", "code: TS_WEATHER_CITY"),
        "code 가 중복");
  }

  @Test
  void 세계관_번호와_시작_장소를_적을_수_있다() {
    assertThat(errorsOf(VALID.replace("zone: {code: TS, name: 테스트}",
        "zone: {code: TS, name: 테스트, world_id: 2, start_place: TS_TOWN}"))).isEmpty();
  }

  @Test
  void 시작_장소가_없는_장소면_오류() {
    assertHasError(VALID.replace("zone: {code: TS, name: 테스트}",
        "zone: {code: TS, name: 테스트, start_place: TS_NOPE}"), "start_place");
  }

  @Test
  void 세계관_번호가_1보다_작거나_정수가_아니면_오류() {
    assertHasError(VALID.replace("zone: {code: TS, name: 테스트}",
        "zone: {code: TS, name: 테스트, world_id: 0}"), "world_id");
    assertHasError(VALID.replace("zone: {code: TS, name: 테스트}",
        "zone: {code: TS, name: 테스트, world_id: abc}"), "정수");
  }

  @Test
  void 인사말이_목록이_아니면_오류() {
    assertHasError(
        VALID.replace("farewell: 또 오게.", "farewell: 또 오게.\n    greetings: 안녕"),
        "문장 목록");
  }

  @Test
  void 둘러대는_말이_너무_길면_오류() {
    String longLine = "가".repeat(301);
    assertHasError(
        VALID.replace("farewell: 또 오게.",
            "farewell: 또 오게.\n    busy_lines: [\"" + longLine + "\"]"),
        "300자를 넘음");
  }

  @Test
  void 인사말과_둘러대는_말을_읽는다() {
    ContentParser parser = new ContentParser();
    parser.addFile("test.yaml", ContentYamlReader.read(
        VALID.replace("farewell: 또 오게.",
            "farewell: 또 오게.\n    greetings: [안녕, 어서 와]\n    busy_lines: [바빠]")));
    ContentSet.NpcDef npc = parser.build().npcs().stream()
        .filter(n -> n.code().equals("TS_NPC_B")).findFirst().orElseThrow();

    assertThat(npc.greetings()).containsExactly("안녕", "어서 와");
    assertThat(npc.busyLines()).containsExactly("바빠");
  }

}