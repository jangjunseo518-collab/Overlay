package com.overlay.overlay.game.core.content.load;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

// 서버에 실제로 실리는 콘텐츠 파일(resources/content/*/*.yaml)이 문법과 규칙을 지키는지 확인한다
class ContentFilesTest {

  @Test
  void 실제_콘텐츠_파일은_세계관별로_오류가_없다() throws IOException {
    Resource[] files = new PathMatchingResourcePatternResolver()
        .getResources("classpath*:content/*/*.yaml");
    assertThat(files).isNotEmpty();

    // 폴더 하나가 세계관 하나
    Map<String, ContentParser> parsers = new TreeMap<>();
    for (Resource file : files) {
      String path = file.getURL().getPath();
      String folder = path.substring(0, path.lastIndexOf('/'));
      ContentParser parser = parsers.computeIfAbsent(folder, k -> new ContentParser());
      String text = new String(file.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
      parser.addFile(file.getFilename(), ContentYamlReader.read(text));
    }

    List<String> errors = new ArrayList<>();
    for (Map.Entry<String, ContentParser> e : parsers.entrySet()) {
      errors.addAll(e.getValue().errors());
      if (e.getValue().errors().isEmpty()) {
        errors.addAll(ContentValidator.validate(e.getValue().build()));
      }
    }
    assertThat(errors).isEmpty();
  }
}