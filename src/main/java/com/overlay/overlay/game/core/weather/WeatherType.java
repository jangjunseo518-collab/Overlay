package com.overlay.overlay.game.core.weather;

public enum WeatherType {
  CLEAR("맑음"),
  RAIN("비"),
  SNOW("눈");

  private final String label;

  WeatherType(String label) {
    this.label = label;
  }

  public String getLabel() {
    return label;
  }
}