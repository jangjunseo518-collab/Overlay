package com.overlay.overlay.game.core.content.load;

import com.overlay.overlay.game.core.content.entity.NpcMobility;
import com.overlay.overlay.game.core.content.load.ContentSet.AreaDef;
import com.overlay.overlay.game.core.content.load.ContentSet.CategoryDef;
import com.overlay.overlay.game.core.content.load.ContentSet.CodexRef;
import com.overlay.overlay.game.core.content.load.ContentSet.EntryDef;
import com.overlay.overlay.game.core.content.load.ContentSet.LinkDef;
import com.overlay.overlay.game.core.content.load.ContentSet.NpcDef;
import com.overlay.overlay.game.core.content.load.ContentSet.PlaceDef;
import com.overlay.overlay.game.core.content.load.ContentSet.SpotDef;
import com.overlay.overlay.game.core.content.load.ContentSet.StageDef;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import com.overlay.overlay.game.core.content.load.ContentSet.RuleDef;
import com.overlay.overlay.game.core.content.load.ContentSet.WeatherProfileDef;
import com.overlay.overlay.game.core.weather.Season;
import java.util.EnumSet;

// ContentSet 의 내용을 검사한다. 오류를 하나 찾고 멈추지 않고 전부 모아서 돌려준다.
// 길이 제한은 V35 테이블의 컬럼 길이와 같아야 한다.
public final class ContentValidator {

  private static final Pattern ZONE_CODE = Pattern.compile("[A-Z][A-Z0-9]{0,9}");
  private static final Pattern CODE = Pattern.compile("[A-Z][A-Z0-9_]{1,59}");
  private static final Pattern KIND = Pattern.compile("[A-Z][A-Z0-9_]{1,29}");
  private static final int ATTRIBUTES_MAX = 4000;

  private final ContentSet set;
  private final List<String> errors = new ArrayList<>();
  private String prefix;

  private ContentValidator(ContentSet set) {
    this.set = set;
  }

  public static List<String> validate(ContentSet set) {
    ContentValidator v = new ContentValidator(set);
    v.run();
    return v.errors;
  }

  private void run() {
    if (set.zone() == null) {
      errors.add("zone 정의가 없음 (zone: {code: AS, name: 이름} 을 한 파일에 적기)");
      return;
    }
    String zoneCode = set.zone().code();
    if (!ZONE_CODE.matcher(zoneCode).matches()) {
      errors.add("zone.code: 영문 대문자와 숫자로 10자 이내여야 함 (현재: " + zoneCode + ")");
    }
    length(set.zone().name(), 100, "zone.name");
    if (set.zone().worldId() != null && set.zone().worldId() < 1) {
      errors.add("zone.world_id: 1 이상이어야 함");
    }
    prefix = zoneCode + "_";

    Set<String> categoryCodes = categories();
    Set<String> profileCodes = weatherProfiles();
    Set<String> placeCodes = places(categoryCodes, profileCodes);
    if (set.zone().startPlace() != null && !placeCodes.contains(set.zone().startPlace())) {
      errors.add("zone.start_place: 존재하지 않는 장소 " + set.zone().startPlace());
    }
    links(placeCodes);
    npcs(placeCodes);
    entries(categoryCodes);
  }

  private Set<String> categories() {
    Set<String> codes = new HashSet<>();
    for (CategoryDef c : set.categories()) {
      String what = "categories[" + c.code() + "]";
      code(c.code(), what);
      unique(codes, c.code(), what);
      length(c.name(), 100, what + ".name");
    }
    return codes;
  }

  private Set<String> weatherProfiles() {
    Set<String> codes = new HashSet<>();
    for (WeatherProfileDef p : set.weatherProfiles()) {
      String what = "weather_profiles[" + p.code() + "]";
      code(p.code(), what);
      unique(codes, p.code(), what);
      length(p.name(), 100, what + ".name");

      for (var e : p.seasonRemap().entrySet()) {
        if (e.getKey() == e.getValue()) {
          errors.add(what + ".season_remap: " + e.getKey() + " 를 자기 자신으로 바꿀 수 없음");
        }
      }

      Set<Season> covered = EnumSet.noneOf(Season.class);
      for (RuleDef r : p.rules()) {
        for (Season s : r.seasons()) {
          if (!covered.add(s)) {
            errors.add(what + ".rules: 계절 " + s + " 의 규칙이 중복됨");
          }
        }
        for (var w : r.weights().entrySet()) {
          if (w.getValue() < 1) {
            errors.add(what + ".rules.weights." + w.getKey() + ": 1 이상이어야 함");
          }
        }
      }
      // 계절 바꿔 보기를 적용한 뒤 보이는 계절마다 규칙이 있어야 한다
      for (Season actual : Season.values()) {
        Season shown = p.seasonRemap().getOrDefault(actual, actual);
        if (!covered.contains(shown)) {
          errors.add(what + ".rules: 계절 " + actual
              + (shown == actual ? "" : " (" + shown + " 로 보임)") + " 에 해당하는 규칙이 없음");
        }
      }
    }
    return codes;
  }

  private void weatherRef(String ref, Set<String> profileCodes, String what) {
    if (ref != null && !profileCodes.contains(ref)) {
      errors.add(what + ".weather: 정의되지 않은 날씨 프로필 " + ref);
    }
  }

  private Set<String> places(Set<String> categoryCodes, Set<String> profileCodes) {
    Set<String> placeCodes = new HashSet<>();
    Set<String> areaCodes = new HashSet<>();

    for (PlaceDef p : set.places()) {
      String what = "places[" + p.code() + "]";
      code(p.code(), what);
      unique(placeCodes, p.code(), what);
      length(p.name(), 100, what + ".name");
      length(p.description(), 2000, what + ".description");
      length(p.imageKey(), 100, what + ".image_key");
      minLevel(p.minLevel(), what);
      codex(p.codex(), categoryCodes, what);
      weatherRef(p.weather(), profileCodes, what);
    }

    for (AreaDef a : set.areas()) {
      String areaWhat = "areas[" + a.code() + "]";
      code(a.code(), areaWhat);
      unique(areaCodes, a.code(), areaWhat);
      length(a.name(), 100, areaWhat + ".name");
      weatherRef(a.weather(), profileCodes, areaWhat);
      if (a.stageMoveAp() < 0) {
        errors.add(areaWhat + ".stage_move_ap: 0 이상이어야 함");
      }
      if (a.stages().isEmpty()) {
        errors.add(areaWhat + ".stages: 단계가 하나 이상 있어야 함");
      }

      Set<Integer> orders = new HashSet<>();
      for (StageDef s : a.stages()) {
        String what = areaWhat + ".stages[" + s.code() + "]";
        code(s.code(), what);
        unique(placeCodes, s.code(), what);
        length(s.name(), 100, what + ".name");
        length(s.description(), 2000, what + ".description");
        length(s.imageKey(), 100, what + ".image_key");
        minLevel(s.minLevel(), what);
        codex(s.codex(), categoryCodes, what);
        weatherRef(s.weather(), profileCodes, what);
        if (s.order() < 0) {
          errors.add(what + ".order: 0 이상이어야 함");
        }
        if (!orders.add(s.order())) {
          errors.add(what + ".order: 같은 구역 안에서 순서 " + s.order() + " 가 중복됨");
        }
      }

      // 숨겨지지 않은 단계는 깊어질수록 입장 레벨이 같거나 높아야 한다
      List<StageDef> chain = a.stages().stream()
          .filter(s -> !s.hidden())
          .sorted(Comparator.comparingInt(StageDef::order))
          .toList();
      if (!a.stages().isEmpty() && chain.isEmpty()) {
        errors.add(areaWhat + ".stages: 숨김이 아닌 단계가 하나 이상 있어야 함");
      }
      for (int i = 1; i < chain.size(); i++) {
        if (chain.get(i).minLevel() < chain.get(i - 1).minLevel()) {
          errors.add(areaWhat + ": 더 깊은 단계 " + chain.get(i).code()
              + " 의 min_level 이 앞 단계 " + chain.get(i - 1).code() + " 보다 낮음");
        }
      }
    }
    return placeCodes;
  }

  private void links(Set<String> placeCodes) {
    Set<String> seen = new HashSet<>();
    for (LinkDef l : set.links()) {
      String what = "links[" + l.from() + " -> " + l.to() + "]";
      boolean ok = true;
      if (!placeCodes.contains(l.from())) {
        errors.add(what + ".from: 존재하지 않는 장소");
        ok = false;
      }
      if (!placeCodes.contains(l.to())) {
        errors.add(what + ".to: 존재하지 않는 장소");
        ok = false;
      }
      if (l.from().equals(l.to())) {
        errors.add(what + ": 같은 장소끼리는 연결할 수 없음");
        ok = false;
      }
      if (l.ap() < 0) {
        errors.add(what + ".ap: 0 이상이어야 함");
      }
      if (ok) {
        if (!seen.add(l.from() + ">" + l.to())
            || (l.twoWay() && !seen.add(l.to() + ">" + l.from()))) {
          errors.add(what + ": 같은 방향의 경로가 중복됨 (two_way 로 이미 만들어졌을 수 있음)");
        }
      }
    }
  }

  private void npcs(Set<String> placeCodes) {
    Set<String> codes = new HashSet<>();
    for (NpcDef n : set.npcs()) {
      String what = "npcs[" + n.code() + "]";
      code(n.code(), what);
      unique(codes, n.code(), what);
      length(n.name(), 100, what + ".name");
      length(n.description(), 1000, what + ".description");
      length(n.farewell(), 300, what + ".farewell");
      lines(n.greetings(), what + ".greetings");
      lines(n.busyLines(), what + ".busy_lines");
      length(n.imageKey(), 100, what + ".image_key");
      if (n.avatarId() != null && n.avatarId() <= 0) {
        errors.add(what + ".avatar_id: 1 이상이어야 함");
      }
      if (!placeCodes.contains(n.home())) {
        errors.add(what + ".home: 존재하지 않는 장소 " + n.home());
      }
      if (n.mobility() == NpcMobility.ROAMING && n.spots().isEmpty()) {
        errors.add(what + ".spots: ROAMING NPC 는 후보 장소가 하나 이상 필요함");
      }
      if (n.mobility() == NpcMobility.STATIONARY && !n.spots().isEmpty()) {
        errors.add(what + ".spots: STATIONARY NPC 에는 후보 장소를 둘 수 없음 (ROAMING 으로 바꾸기)");
      }
      Set<String> spotPlaces = new HashSet<>();
      for (SpotDef s : n.spots()) {
        if (!placeCodes.contains(s.place())) {
          errors.add(what + ".spots: 존재하지 않는 장소 " + s.place());
        }
        if (s.weight() < 1) {
          errors.add(what + ".spots[" + s.place() + "].weight: 1 이상이어야 함");
        }
        if (!spotPlaces.add(s.place())) {
          errors.add(what + ".spots: 장소 " + s.place() + " 가 중복됨");
        }
      }
    }
  }

  private void entries(Set<String> categoryCodes) {
    Set<String> codes = new HashSet<>();
    for (EntryDef e : set.entries()) {
      String what = "entries[" + e.code() + "]";
      code(e.code(), what);
      unique(codes, e.code(), what);
      if (!KIND.matcher(e.kind()).matches()) {
        errors.add(what + ".kind: 영문 대문자와 _ 로 2~30자여야 함 (현재: " + e.kind() + ")");
      }
      length(e.name(), 100, what + ".name");
      length(e.description(), 2000, what + ".description");
      length(e.rarity(), 20, what + ".rarity");
      length(e.imageKey(), 100, what + ".image_key");
      codex(e.codex(), categoryCodes, what);
      if (SimpleJson.write(e.attributes()).length() > ATTRIBUTES_MAX) {
        errors.add(what + ".attributes: JSON 으로 바꾼 길이가 " + ATTRIBUTES_MAX + "자를 넘음");
      }
    }
  }

  // ---- 공통 검사 ----

  private void code(String code, String what) {
    if (!CODE.matcher(code).matches()) {
      errors.add(what + ".code: 영문 대문자, 숫자, _ 로 2~60자여야 함 (현재: " + code + ")");
    } else if (!code.startsWith(prefix)) {
      errors.add(what + ".code: 이 세계관의 code 는 " + prefix + " 로 시작해야 함");
    }
  }

  private void unique(Set<String> seen, String code, String what) {
    if (!seen.add(code)) {
      errors.add(what + ": code 가 중복됨");
    }
  }

  private static final int MAX_NPC_LINES = 20;

  // 인사말, 둘러대는 말: 개수와 한 줄 길이를 제한한다
  private void lines(List<String> lines, String what) {
    if (lines.size() > MAX_NPC_LINES) {
      errors.add(what + ": " + MAX_NPC_LINES + "개를 넘음 (" + lines.size() + "개)");
    }
    for (int i = 0; i < lines.size(); i++) {
      length(lines.get(i), 300, what + "[" + i + "]");
    }
  }

  private void length(String value, int max, String what) {
    if (value != null && value.length() > max) {
      errors.add(what + ": " + max + "자를 넘음 (" + value.length() + "자)");
    }
  }

  private void minLevel(int level, String what) {
    if (level < 1) {
      errors.add(what + ".min_level: 1 이상이어야 함");
    }
  }

  private void codex(CodexRef ref, Set<String> categoryCodes, String what) {
    if (ref != null && !categoryCodes.contains(ref.category())) {
      errors.add(what + ".codex.category: 정의되지 않은 도감 분류 " + ref.category());
    }
  }
}