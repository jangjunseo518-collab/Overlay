package com.overlay.overlay.game.core.ap;

// 가진 AP 보다 많이 쓰려 할 때
public class InsufficientApException extends RuntimeException {

  public InsufficientApException(int have, int need) {
    super("AP 가 부족합니다. 보유 " + have + ", 필요 " + need);
  }
}