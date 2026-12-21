package com.overlay.overlay.game.core.content.load;

final class ContentTestYaml {

  private ContentTestYaml() {
  }

  static final String VALID = """
      zone: {code: TS, name: 테스트}
      categories:
        - {code: TS_MONSTER, name: 몬스터, order: 1}
      weather_profiles:
        - code: TS_WEATHER_CITY
          name: 도시
          rules:
            - {seasons: [SPRING, SUMMER, AUTUMN], weights: {CLEAR: 80, RAIN: 20}}
            - {seasons: [WINTER], weights: {CLEAR: 80, SNOW: 20}}
        - code: TS_WEATHER_FOREST
          name: 숲
          season_remap: {WINTER: SUMMER}
          rules:
            - {seasons: [SPRING, SUMMER, AUTUMN], weights: {CLEAR: 60, RAIN: 40}}
      areas:
        - code: TS_LAB
          name: 미궁
          stages:
            - {code: TS_LAB_S1, order: 10, name: 상층, min_level: 1, description: 상층이다, weather: TS_WEATHER_FOREST}
            - {code: TS_LAB_S2, order: 20, name: 중간 계층, min_level: 8, description: 중간이다}
            - {code: TS_LAB_HID, order: 25, name: 숨겨진 방, min_level: 8, description: 비밀, hidden: true}
      places:
        - {code: TS_TOWN, name: 마을, kind: TOWN, description: 작은 마을, weather: TS_WEATHER_CITY}
        - {code: TS_TAVERN, name: 주점, kind: BUILDING, description: 시끌벅적한 곳}
      links:
        - {from: TS_TOWN, to: TS_TAVERN}
        - {from: TS_TOWN, to: TS_LAB_S1, ap: 3}
      npcs:
        - code: TS_NPC_A
          name: 갑
          home: TS_TOWN
          mobility: ROAMING
          description: 돌아다니는 사람
          farewell: 다음에 보자.
          spots:
            - {place: TS_TOWN, weight: 3}
            - {place: TS_TAVERN, weight: 1}
        - code: TS_NPC_B
          name: 을
          home: TS_TAVERN
          mobility: STATIONARY
          description: 늘 있는 사람
          farewell: 또 오게.
      entries:
        - code: TS_GOBLIN
          kind: MONSTER
          name: 고블린
          description: 작다
          codex: {category: TS_MONSTER, order: 1}
          attributes: {hp: 12, drops: [TS_POTION]}
      """;
}