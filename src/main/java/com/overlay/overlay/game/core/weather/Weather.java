package com.overlay.overlay.game.core.weather;

/**
 * 어떤 장소의 한 시점의 계절과 날씨.
 *
 * @param season 그 장소에서 보이는 계절 (계절 바꿔 보기 규칙이 적용된 뒤의 값)
 * @param type   날씨
 */
public record Weather(Season season, WeatherType type) {

}