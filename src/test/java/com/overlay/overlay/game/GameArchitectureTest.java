package com.overlay.overlay.game;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/**
 * 게임 패키지 구조 규칙. 공통 엔진(core)이 특정 세계관에 묶이는 것을 막는다.
 */
class GameArchitectureTest {

  private static final JavaClasses CLASSES = new ClassFileImporter()
      .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
      .importPackages("com.overlay.overlay");

  @Test
  void core는_세계관_패키지에_의존하지_않는다() {
    noClasses().that().resideInAPackage("..game.core..")
        .should().dependOnClassesThat().resideInAnyPackage(
            "..game.astelsaga..", "..game.creaturedim..", "..game.crossinglane..")
        .allowEmptyShould(true)
        .check(CLASSES);
  }

  @Test
  void 기존_패키지는_game_패키지를_사용하지_않는다() {
    noClasses().that().resideOutsideOfPackage("..game..")
        .should().dependOnClassesThat().resideInAPackage("..game..")
        .allowEmptyShould(true)
        .check(CLASSES);
  }
}