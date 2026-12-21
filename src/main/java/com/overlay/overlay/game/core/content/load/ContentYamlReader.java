package com.overlay.overlay.game.core.content.load;

import java.io.InputStream;
import java.util.Map;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

// yaml 한 파일을 Map 으로 읽는다. 안전한 생성자만 쓰고, 같은 키가 두 번 나오면 오류로 본다
public final class ContentYamlReader {

  private ContentYamlReader() {
  }

  public static Map<String, Object> read(String yaml) {
    return toMap(newYaml().load(yaml));
  }

  public static Map<String, Object> read(InputStream in) {
    return toMap(newYaml().load(in));
  }

  private static Yaml newYaml() {
    LoaderOptions options = new LoaderOptions();
    options.setAllowDuplicateKeys(false);
    return new Yaml(new SafeConstructor(options));
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> toMap(Object root) {
    if (root == null) {
      return null;
    }
    if (!(root instanceof Map)) {
      throw new IllegalArgumentException("최상위가 key: value 형태가 아님");
    }
    return (Map<String, Object>) root;
  }
}