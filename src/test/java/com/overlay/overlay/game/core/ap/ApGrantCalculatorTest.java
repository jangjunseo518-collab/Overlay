package com.overlay.overlay.game.core.ap;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ApGrantCalculatorTest {

  private static final ApPolicy POLICY = new ApPolicy(20, 100);
  private static final LocalDate DAY = LocalDate.of(2027, 3, 10);

  @Test
  void 같은_날이면_지급이_없다() {
    assertThat(ApGrantCalculator.grant(20, DAY, DAY, POLICY))
        .isEqualTo(new ApGrantCalculator.Result(20, 0));
  }

  @Test
  void 하루_지나면_하루치를_받는다() {
    assertThat(ApGrantCalculator.grant(20, DAY, DAY.plusDays(1), POLICY))
        .isEqualTo(new ApGrantCalculator.Result(40, 20));
  }

  @Test
  void 오래_쉬어도_상한까지만_채워진다() {
    assertThat(ApGrantCalculator.grant(20, DAY, DAY.plusDays(10), POLICY))
        .isEqualTo(new ApGrantCalculator.Result(100, 80));
  }

  @Test
  void 상한에_가까우면_남은_만큼만_받는다() {
    assertThat(ApGrantCalculator.grant(90, DAY, DAY.plusDays(1), POLICY))
        .isEqualTo(new ApGrantCalculator.Result(100, 10));
  }

  @Test
  void 이미_상한_이상이면_지급분이_사라지고_깎이지도_않는다() {
    assertThat(ApGrantCalculator.grant(150, DAY, DAY.plusDays(3), POLICY))
        .isEqualTo(new ApGrantCalculator.Result(150, 0));
  }

  @Test
  void 날짜가_뒤로_가도_지급이_없다() {
    assertThat(ApGrantCalculator.grant(5, DAY, DAY.minusDays(1), POLICY))
        .isEqualTo(new ApGrantCalculator.Result(5, 0));
  }
}