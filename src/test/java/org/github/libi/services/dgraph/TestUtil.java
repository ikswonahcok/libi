/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.approvej.yaml.jackson.YamlPrintFormat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.approvej.yaml.jackson.YamlPrintFormat.yaml;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class TestUtil {

  private static YAMLMapper yamlMapper = YAMLMapper.builder()
      .findAndAddModules()
      .defaultPropertyInclusion(
          JsonInclude.Value.construct(JsonInclude.Include.NON_NULL, JsonInclude.Include.NON_NULL)
      )
      .build();

  public static YamlPrintFormat yamlPrintFormat() {
    return yaml(yamlMapper);
  }

  public static BufferedReader loadResourceAsBufferedReader(String path) {
    var is = TestUtil.class.getClassLoader().getResourceAsStream(path);
    return new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
  }

  public static Stream<String> loadResourceAsLines(String path) {
    var reader = loadResourceAsBufferedReader(path);
    return reader.lines().onClose(() -> {
      try {
        reader.close();
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    });
  }
}
