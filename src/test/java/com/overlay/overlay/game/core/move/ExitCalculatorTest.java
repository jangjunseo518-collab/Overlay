package com.overlay.overlay.game.core.move;

import static org.assertj.core.api.Assertions.assertThat;

import com.overlay.overlay.game.core.move.ExitCalculator.Exit;
import com.overlay.overlay.game.core.move.ExitCalculator.Link;
import com.overlay.overlay.game.core.move.ExitCalculator.Node;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExitCalculatorTest {

  private static final Node TOWN = new Node(1L, false, null, null);
  private static final Node S1 = new Node(11L, false, 7L, 10);
  private static final Node S2 = new Node(12L, false, 7L, 20);
  private static final Node S3 = new Node(13L, false, 7L, 30);
  private static final Node HIDDEN = new Node(14L, true, 7L, 25);
  private static final List<Node> STAGES = List.of(S3, S1, S2, HIDDEN);

  @Test
  void 단계가_아닌_장소는_적어_둔_길만_있다() {
    List<Link> links = List.of(new Link(2L, 0), new Link(11L, 2));

    assertThat(ExitCalculator.exits(TOWN, links, List.of(), 0))
        .containsExactly(new Exit(2L, 0), new Exit(11L, 2));
  }

  @Test
  void 첫_단계는_다음_단계로만_이어진다() {
    assertThat(ExitCalculator.exits(S1, List.of(), STAGES, 3))
        .containsExactly(new Exit(12L, 3));
  }

  @Test
  void 중간_단계는_앞뒤_단계로_이어진다() {
    assertThat(ExitCalculator.exits(S2, List.of(), STAGES, 3))
        .containsExactly(new Exit(11L, 3), new Exit(13L, 3));
  }

  @Test
  void 숨겨진_단계는_순서에서_빠진다() {
    assertThat(ExitCalculator.exits(S3, List.of(), STAGES, 3))
        .containsExactly(new Exit(12L, 3));
  }

  @Test
  void 숨겨진_단계에서는_적어_둔_길로만_나갈_수_있다() {
    assertThat(ExitCalculator.exits(HIDDEN, List.of(new Link(11L, 0)), STAGES, 3))
        .containsExactly(new Exit(11L, 0));
  }

  @Test
  void 적어_둔_길이_단계_이동보다_우선한다() {
    assertThat(ExitCalculator.exits(S1, List.of(new Link(12L, 1), new Link(1L, 0)), STAGES, 3))
        .containsExactly(new Exit(1L, 0), new Exit(12L, 1));
  }

  @Test
  void 자기_자신으로_가는_길은_없다() {
    assertThat(ExitCalculator.exits(S2, List.of(new Link(12L, 5)), STAGES, 3))
        .containsExactly(new Exit(11L, 3), new Exit(13L, 3));
  }
}