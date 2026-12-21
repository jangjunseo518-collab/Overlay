package com.overlay.overlay.game.core.content.load;

import com.overlay.overlay.game.core.content.entity.NpcMobility;
import com.overlay.overlay.game.core.content.entity.PlaceKind;
import com.overlay.overlay.game.core.content.load.ContentSet.AreaDef;
import com.overlay.overlay.game.core.content.load.ContentSet.CategoryDef;
import com.overlay.overlay.game.core.content.load.ContentSet.CodexRef;
import com.overlay.overlay.game.core.content.load.ContentSet.EntryDef;
import com.overlay.overlay.game.core.content.load.ContentSet.LinkDef;
import com.overlay.overlay.game.core.content.load.ContentSet.NpcDef;
import com.overlay.overlay.game.core.content.load.ContentSet.PlaceDef;
import com.overlay.overlay.game.core.content.load.ContentSet.RuleDef;
import com.overlay.overlay.game.core.content.load.ContentSet.SpotDef;
import com.overlay.overlay.game.core.content.load.ContentSet.StageDef;
import com.overlay.overlay.game.core.content.load.ContentSet.WeatherProfileDef;
import com.overlay.overlay.game.core.content.load.ContentSet.ZoneDef;
import com.overlay.overlay.game.core.weather.Season;
import com.overlay.overlay.game.core.weather.WeatherType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

// yaml 에서 읽은 Map 을 ContentSet 으로 바꾼다. 여기서는 모양(키, 자료형, 기본값)만 검사하고,
// 코드 중복이나 참조 같은 내용 검사는 ContentValidator 가 한다.
// 한 세계관의 파일 여러 개를 addFile 로 차례로 넣은 뒤 build 한다.
public final class ContentParser {

  private static final Set<String> ROOT_KEYS =
      Set.of("zone", "categories", "weather_profiles", "areas", "places", "links", "npcs",
          "entries");

  private final List<String> errors = new ArrayList<>();
  private ZoneDef zone;
  private final List<CategoryDef> categories = new ArrayList<>();
  private final List<WeatherProfileDef> weatherProfiles = new ArrayList<>();
  private final List<AreaDef> areas = new ArrayList<>();
  private final List<PlaceDef> places = new ArrayList<>();
  private final List<LinkDef> links = new ArrayList<>();
  private final List<NpcDef> npcs = new ArrayList<>();
  private final List<EntryDef> entries = new ArrayList<>();

  public List<String> errors() {
    return Collections.unmodifiableList(errors);
  }

  public void addError(String message) {
    errors.add(message);
  }

  public ContentSet build() {
    return new ContentSet(zone, List.copyOf(categories), List.copyOf(weatherProfiles),
        List.copyOf(areas), List.copyOf(places), List.copyOf(links), List.copyOf(npcs),
        List.copyOf(entries));
  }

  public void addFile(String source, Map<String, Object> root) {
    if (root == null) {
      return;
    }
    checkKeys(root, source, ROOT_KEYS);

    Object z = root.get("zone");
    if (z != null) {
      Map<String, Object> m = asMap(z, source + ": zone");
      if (m != null) {
        parseZone(m, source + ": zone");
      }
    }
    each(root.get("categories"), source + ": categories", this::parseCategory);
    each(root.get("weather_profiles"), source + ": weather_profiles",
        this::parseWeatherProfile);
    each(root.get("areas"), source + ": areas", this::parseArea);
    each(root.get("places"), source + ": places", this::parsePlace);
    each(root.get("links"), source + ": links", this::parseLink);
    each(root.get("npcs"), source + ": npcs", this::parseNpc);
    each(root.get("entries"), source + ": entries", this::parseEntry);
  }

  private void parseZone(Map<String, Object> m, String path) {
    int before = errors.size();
    checkKeys(m, path, Set.of("code", "name", "world_id", "start_place"));
    String code = str(m, "code", path, true);
    String name = str(m, "name", path, true);
    Long worldId = null;
    Object rawWorldId = m.get("world_id");
    if (rawWorldId != null) {
      if (rawWorldId instanceof Integer i) {
        worldId = i.longValue();
      } else {
        errors.add(path + ".world_id: 정수여야 함");
      }
    }
    String startPlace = str(m, "start_place", path, false);
    if (errors.size() != before) {
      return;
    }
    if (zone != null) {
      errors.add(path + ": zone 이 여러 파일에 정의되어 있음 (한 세계관에 한 번만)");
      return;
    }
    zone = new ZoneDef(code, name, worldId, startPlace);
  }

  private void parseCategory(Map<String, Object> m, String path) {
    int before = errors.size();
    checkKeys(m, path, Set.of("code", "name", "order"));
    String code = str(m, "code", path, true);
    String name = str(m, "name", path, true);
    Integer order = intv(m, "order", path, 0);
    if (errors.size() == before) {
      categories.add(new CategoryDef(code, name, order));
    }
  }

  private void parseArea(Map<String, Object> m, String path) {
    int before = errors.size();
    checkKeys(m, path, Set.of("code", "name", "stage_move_ap", "weather", "stages"));
    String code = str(m, "code", path, true);
    String name = str(m, "name", path, true);
    Integer moveAp = intv(m, "stage_move_ap", path, 1);
    String weather = str(m, "weather", path, false);
    List<StageDef> stages = new ArrayList<>();
    Object rawStages = m.get("stages");
    if (rawStages == null) {
      errors.add(path + ".stages: 필수 항목이 없음");
    } else {
      each(rawStages, path + ".stages", (sm, sp) -> parseStage(sm, sp, stages));
    }
    if (errors.size() == before) {
      areas.add(new AreaDef(code, name, moveAp, List.copyOf(stages), weather));
    }
  }

  private void parseStage(Map<String, Object> m, String path, List<StageDef> out) {
    int before = errors.size();
    checkKeys(m, path,
        Set.of("code", "name", "order", "description", "min_level", "hidden", "image_key",
            "codex", "weather"));
    String code = str(m, "code", path, true);
    String name = str(m, "name", path, true);
    Integer order = intv(m, "order", path, null);
    String description = str(m, "description", path, true);
    Integer minLevel = intv(m, "min_level", path, 1);
    Boolean hidden = boolv(m, "hidden", path, false);
    String imageKey = str(m, "image_key", path, false);
    CodexRef codex = codex(m, path);
    String weather = str(m, "weather", path, false);
    if (errors.size() == before) {
      out.add(new StageDef(code, name, order, description, minLevel, hidden, imageKey, codex,
          weather));
    }
  }

  private void parsePlace(Map<String, Object> m, String path) {
    int before = errors.size();
    checkKeys(m, path,
        Set.of("code", "name", "kind", "description", "min_level", "image_key", "codex",
            "weather")
    );
    String code = str(m, "code", path, true);
    String name = str(m, "name", path, true);
    String kindText = str(m, "kind", path, true);
    String description = str(m, "description", path, true);
    Integer minLevel = intv(m, "min_level", path, 1);
    String imageKey = str(m, "image_key", path, false);
    CodexRef codex = codex(m, path);
    String weather = str(m, "weather", path, false);
    PlaceKind kind = null;
    if (kindText != null) {
      try {
        kind = PlaceKind.valueOf(kindText);
      } catch (IllegalArgumentException e) {
        errors.add(path + ".kind: TOWN, BUILDING, WILD 중 하나여야 함 (현재: " + kindText + ")");
      }
      if (kind == PlaceKind.STAGE) {
        errors.add(path + ".kind: STAGE 는 areas 의 stages 안에서만 쓴다");
      }
    }
    if (errors.size() == before) {
      places.add(
          new PlaceDef(code, name, kind, description, minLevel, imageKey, codex, weather));
    }
  }

  private void parseWeatherProfile(Map<String, Object> m, String path) {
    int before = errors.size();
    checkKeys(m, path, Set.of("code", "name", "season_remap", "rules"));
    String code = str(m, "code", path, true);
    String name = str(m, "name", path, true);

    Map<Season, Season> remap = new EnumMap<>(Season.class);
    Object rawRemap = m.get("season_remap");
    if (rawRemap != null) {
      Map<String, Object> rm = asMap(rawRemap, path + ".season_remap");
      if (rm != null) {
        for (Map.Entry<String, Object> e : rm.entrySet()) {
          Season from = enumv(Season.class, e.getKey(), path + ".season_remap");
          Season to = enumv(Season.class, e.getValue(), path + ".season_remap." + e.getKey());
          if (from != null && to != null) {
            remap.put(from, to);
          }
        }
      }
    }

    List<RuleDef> rules = new ArrayList<>();
    Object rawRules = m.get("rules");
    if (rawRules == null) {
      errors.add(path + ".rules: 필수 항목이 없음");
    } else {
      each(rawRules, path + ".rules", (rm, rp) -> parseRule(rm, rp, rules));
    }

    if (errors.size() == before) {
      weatherProfiles.add(new WeatherProfileDef(code, name, remap, List.copyOf(rules)));
    }
  }

  private void parseRule(Map<String, Object> m, String path, List<RuleDef> out) {
    int before = errors.size();
    checkKeys(m, path, Set.of("seasons", "weights"));

    List<Season> seasons = new ArrayList<>();
    Object rawSeasons = m.get("seasons");
    if (!(rawSeasons instanceof List<?> seasonList) || seasonList.isEmpty()) {
      errors.add(path + ".seasons: 계절 목록이어야 함 (예: [SPRING, SUMMER])");
    } else {
      for (Object item : seasonList) {
        Season s = enumv(Season.class, item, path + ".seasons");
        if (s != null) {
          seasons.add(s);
        }
      }
    }

    Map<WeatherType, Integer> weights = new EnumMap<>(WeatherType.class);
    Object rawWeights = m.get("weights");
    Map<String, Object> wm = rawWeights == null ? null : asMap(rawWeights, path + ".weights");
    if (rawWeights == null) {
      errors.add(path + ".weights: 필수 항목이 없음");
    } else if (wm != null) {
      for (Map.Entry<String, Object> e : wm.entrySet()) {
        WeatherType type = enumv(WeatherType.class, e.getKey(), path + ".weights");
        if (!(e.getValue() instanceof Integer weight)) {
          errors.add(path + ".weights." + e.getKey() + ": 정수여야 함");
        } else if (type != null) {
          weights.put(type, weight);
        }
      }
      if (wm.isEmpty()) {
        errors.add(path + ".weights: 날씨가 하나 이상 있어야 함");
      }
    }

    if (errors.size() == before) {
      out.add(new RuleDef(List.copyOf(seasons), weights));
    }
  }

  private <E extends Enum<E>> E enumv(Class<E> type, Object value, String path) {
    if (value instanceof String text) {
      try {
        return Enum.valueOf(type, text.strip());
      } catch (IllegalArgumentException e) {
        // 아래에서 오류로 기록
      }
    }
    errors.add(path + ": 알 수 없는 " + type.getSimpleName() + " 값 '" + value + "'");
    return null;
  }

  private void parseLink(Map<String, Object> m, String path) {
    int before = errors.size();
    checkKeys(m, path, Set.of("from", "to", "ap", "two_way"));
    String from = str(m, "from", path, true);
    String to = str(m, "to", path, true);
    Integer ap = intv(m, "ap", path, 0);
    Boolean twoWay = boolv(m, "two_way", path, true);
    if (errors.size() == before) {
      links.add(new LinkDef(from, to, ap, twoWay));
    }
  }

  private void parseNpc(Map<String, Object> m, String path) {
    int before = errors.size();
    checkKeys(m, path,
        Set.of("code", "name", "avatar_id", "home", "mobility", "description", "farewell",
            "image_key", "spots", "greetings", "busy_lines"));
    String code = str(m, "code", path, true);
    String name = str(m, "name", path, true);
    Long avatarId = longv(m, "avatar_id", path);
    String home = str(m, "home", path, true);
    String mobilityText = str(m, "mobility", path, true);
    String description = str(m, "description", path, true);
    String farewell = str(m, "farewell", path, true);
    String imageKey = str(m, "image_key", path, false);
    NpcMobility mobility = null;
    if (mobilityText != null) {
      try {
        mobility = NpcMobility.valueOf(mobilityText);
      } catch (IllegalArgumentException e) {
        errors.add(path + ".mobility: STATIONARY, ROAMING 중 하나여야 함 (현재: "
            + mobilityText + ")");
      }
    }
    List<SpotDef> spots = new ArrayList<>();
    each(m.get("spots"), path + ".spots", (sm, sp) -> {
      int b = errors.size();
      checkKeys(sm, sp, Set.of("place", "weight"));
      String place = str(sm, "place", sp, true);
      Integer weight = intv(sm, "weight", sp, 1);
      if (errors.size() == b) {
        spots.add(new SpotDef(place, weight));
      }
    });
    List<String> greetings = strings(m, "greetings", path);
    List<String> busyLines = strings(m, "busy_lines", path);
    if (errors.size() == before) {
      npcs.add(new NpcDef(code, name, avatarId, home, mobility, description, farewell,
          imageKey, List.copyOf(spots), List.copyOf(greetings), List.copyOf(busyLines)));
    }
  }

  private void parseEntry(Map<String, Object> m, String path) {
    int before = errors.size();
    checkKeys(m, path,
        Set.of("code", "kind", "name", "description", "rarity", "image_key", "codex",
            "attributes"));
    String code = str(m, "code", path, true);
    String kind = str(m, "kind", path, true);
    String name = str(m, "name", path, true);
    String description = str(m, "description", path, true);
    String rarity = str(m, "rarity", path, false);
    String imageKey = str(m, "image_key", path, false);
    CodexRef codex = codex(m, path);
    Map<String, Object> attributes = new LinkedHashMap<>();
    Object rawAttributes = m.get("attributes");
    if (rawAttributes != null) {
      Map<String, Object> am = asMap(rawAttributes, path + ".attributes");
      if (am != null) {
        attributes.putAll(am);
      }
    }
    if (errors.size() == before) {
      entries.add(new EntryDef(code, kind, name, description, rarity, imageKey, codex,
          attributes));
    }
  }

  private CodexRef codex(Map<String, Object> parent, String path) {
    Object raw = parent.get("codex");
    if (raw == null) {
      return null;
    }
    String p = path + ".codex";
    Map<String, Object> m = asMap(raw, p);
    if (m == null) {
      return null;
    }
    checkKeys(m, p, Set.of("category", "order"));
    String category = str(m, "category", p, true);
    Integer order = intv(m, "order", p, null);
    return category == null ? null : new CodexRef(category, order);
  }

  // ---- 공통 도우미 ----

  private void each(Object list, String path, BiConsumer<Map<String, Object>, String> fn) {
    if (list == null) {
      return;
    }
    if (!(list instanceof List<?> items)) {
      errors.add(path + ": 목록(- 로 시작하는 줄들)이어야 함");
      return;
    }
    for (int i = 0; i < items.size(); i++) {
      String itemPath = path + "[" + i + "]";
      Map<String, Object> m = asMap(items.get(i), itemPath);
      if (m != null) {
        fn.accept(m, itemPath);
      }
    }
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> asMap(Object o, String path) {
    if (o instanceof Map<?, ?>) {
      return (Map<String, Object>) o;
    }
    errors.add(path + ": key: value 형태여야 함");
    return null;
  }

  private void checkKeys(Map<String, Object> m, String path, Set<String> allowed) {
    for (String key : m.keySet()) {
      if (!allowed.contains(key)) {
        errors.add(path + ": 알 수 없는 항목 '" + key + "' (오타인지 확인)");
      }
    }
  }

  // 값이 없거나 빈 문자열이면 required 일 때 오류. 문자열이 아닌 값(숫자, yes/no 등)은 오류
  private String str(Map<String, Object> m, String key, String path, boolean required) {
    Object v = m.get(key);
    if (v == null) {
      if (required) {
        errors.add(path + "." + key + ": 필수 항목이 없음");
      }
      return null;
    }
    if (!(v instanceof String s)) {
      errors.add(path + "." + key + ": 문자열이어야 함 (yes, no, 숫자로만 된 값은 따옴표로 감싸기)");
      return null;
    }
    String trimmed = s.strip();
    if (trimmed.isEmpty()) {
      if (required) {
        errors.add(path + "." + key + ": 비어 있음");
      }
      return null;
    }
    return trimmed;
  }

  // 문장 목록. 없으면 빈 목록
  private List<String> strings(Map<String, Object> m, String key, String path) {
    Object v = m.get(key);
    if (v == null) {
      return List.of();
    }
    if (!(v instanceof List<?> items)) {
      errors.add(path + "." + key + ": 문장 목록(- 로 시작하는 줄들)이어야 함");
      return List.of();
    }
    List<String> out = new ArrayList<>();
    for (int i = 0; i < items.size(); i++) {
      if (!(items.get(i) instanceof String s) || s.strip().isEmpty()) {
        errors.add(path + "." + key + "[" + i + "]: 비어 있지 않은 문자열이어야 함 (따옴표로 감싸기)");
        continue;
      }
      out.add(s.strip());
    }
    return out;
  }

  private Integer intv(Map<String, Object> m, String key, String path, Integer defaultValue) {
    Object v = m.get(key);
    if (v == null) {
      if (defaultValue == null) {
        errors.add(path + "." + key + ": 필수 항목이 없음");
      }
      return defaultValue;
    }
    if (v instanceof Integer i) {
      return i;
    }
    errors.add(path + "." + key + ": 정수여야 함");
    return defaultValue;
  }

  private Long longv(Map<String, Object> m, String key, String path) {
    Object v = m.get(key);
    if (v == null) {
      return null;
    }
    if (v instanceof Integer i) {
      return i.longValue();
    }
    if (v instanceof Long l) {
      return l;
    }
    errors.add(path + "." + key + ": 정수여야 함");
    return null;
  }

  private Boolean boolv(Map<String, Object> m, String key, String path, boolean defaultValue) {
    Object v = m.get(key);
    if (v == null) {
      return defaultValue;
    }
    if (v instanceof Boolean b) {
      return b;
    }
    errors.add(path + "." + key + ": true 또는 false 여야 함");
    return defaultValue;
  }
}