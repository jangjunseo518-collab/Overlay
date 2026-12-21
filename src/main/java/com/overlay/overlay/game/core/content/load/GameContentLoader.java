package com.overlay.overlay.game.core.content.load;

import com.overlay.overlay.game.core.ConditionalOnGameEnabled;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

// 서버가 시작될 때 resources/content/<폴더>/*.yaml 을 읽어 DB 에 반영한다. 폴더 하나가 세계관 하나다.
// 검증에 실패하면 서버를 멈추지 않고 로그만 남기고 그 세계관은 건너뛴다 (기존 DB 내용 유지).
@Slf4j
@Component
@ConditionalOnGameEnabled
@RequiredArgsConstructor
public class GameContentLoader implements ApplicationRunner {

  private static final String PATTERN = "classpath*:content/*/*.yaml";

  private final ContentSyncService syncService;

  @Override
  public void run(ApplicationArguments args) {
    try {
      load(new PathMatchingResourcePatternResolver().getResources(PATTERN));
    } catch (Exception e) {
      log.error("게임 콘텐츠를 불러오지 못함", e);
    }
  }

  void load(Resource[] resources) {
    if (resources.length == 0) {
      log.info("게임 콘텐츠 파일이 없음 ({})", PATTERN);
      return;
    }
    Map<String, List<Resource>> byFolder = new TreeMap<>();
    for (Resource r : resources) {
      byFolder.computeIfAbsent(folderOf(r), k -> new ArrayList<>()).add(r);
    }
    byFolder.forEach(this::loadZone);
  }

  private void loadZone(String folder, List<Resource> files) {
    files.sort(Comparator.comparing((Resource r) -> String.valueOf(r.getFilename())));

    ContentParser parser = new ContentParser();
    for (Resource r : files) {
      String source = folder + "/" + r.getFilename();
      try (InputStream in = r.getInputStream()) {
        parser.addFile(source, ContentYamlReader.read(in));
      } catch (Exception e) {
        parser.addError(source + ": 파일을 읽지 못함 - " + e.getMessage());
      }
    }

    ContentSet set = parser.build();
    List<String> errors = new ArrayList<>(parser.errors());
    if (errors.isEmpty()) {
      errors.addAll(ContentValidator.validate(set));
    }
    if (!errors.isEmpty()) {
      log.error("게임 콘텐츠 '{}' 검증 실패 {}건, 이번에는 반영하지 않음:\n - {}",
          folder, errors.size(), String.join("\n - ", errors));
      return;
    }

    try {
      syncService.sync(set);
      log.info("게임 콘텐츠 '{}' 반영 완료: 장소 {}, 구역 {}, NPC {}, 항목 {}",
          folder, set.places().size(), set.areas().size(), set.npcs().size(),
          set.entries().size());
    } catch (Exception e) {
      log.error("게임 콘텐츠 '{}' 반영 중 오류, 변경은 되돌려짐", folder, e);
    }
  }

  private static String folderOf(Resource r) {
    try {
      String[] parts = r.getURL().getPath().split("/");
      return parts[parts.length - 2];
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }
}