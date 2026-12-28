/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.gradle;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.tuple.Pair;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.DependencyCategory;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class GradleOutputUtil {
  private static final Pattern PROJECT_START = Pattern.compile("^Project '(.+)'$");
  private static final Pattern ROOT_PROJECT_START = Pattern.compile("^Root project '(.+)'$");
  private static final Pattern DEPENDENCY_CATEGORY = Pattern.compile("^(.+) - (.+)$");
  private static final Pattern PROJECT_DEPENDENCY_IN_TREE = Pattern.compile("^project '?([\\w\\-.:]+)'?.*?( \\(.*\\))?$");
  private static final Pattern ARTIFACT_DEPENDENCY_IN_TREE = Pattern.compile("^([\\w\\-.]+):([\\w\\-.]+)(?::[\\w\\-.]+)?.*?( \\(.*\\))?$");
  private static final Pattern PROPERTY =
      Pattern.compile("^([a-zA-Z0-9_.-]+):\\s*(.*)$");

  private static final Map<String, DependencyCategory> LINE_START_2_CATEGORY = Map.of(
      "compileClasspath", DependencyCategory.COMPILE_CLASSPATH,
      "runtimeClasspath", DependencyCategory.RUNTIME_CLASSPATH
  );

  public static Optional<String> getProjectNameFromStartProjectSection(String line) {
    return Stream.of(PROJECT_START, ROOT_PROJECT_START)
        .map(p -> p.matcher(line))
        .filter(Matcher::matches)
        .map(m -> m.group(1))
        .findFirst();
  }

  public static Optional<DependencyCategory> getDependencyCategory(String line) {
    return Optional.of(DEPENDENCY_CATEGORY)
        .map(p -> p.matcher(line))
        .filter(Matcher::matches)
        .map(m -> m.group(1))
        .filter(LINE_START_2_CATEGORY::containsKey)
        .map(LINE_START_2_CATEGORY::get);
  }

  public static boolean isUnknownCategory(String line) {
    return Optional.of(line)
        .map(DEPENDENCY_CATEGORY::matcher)
        .filter(Matcher::matches)
        .map(m -> m.group(1))
        .filter(c -> !LINE_START_2_CATEGORY.containsKey(c))
        .isPresent();
  }

  public static Optional<String> getProjectDependencyInTree(String line) {
    return Optional.of(PROJECT_DEPENDENCY_IN_TREE)
        .map(p -> p.matcher(line))
        .filter(Matcher::matches)
        .filter(m -> !" (c)".equals(m.group(2)))
        .map(m -> m.group(1));
  }

  public static Optional<Artifact> getArtifactDependencyInTree(String line) {
    return Optional.of(ARTIFACT_DEPENDENCY_IN_TREE)
        .map(p -> p.matcher(line))
        .filter(Matcher::matches)
        .filter(m -> !" (c)".equals(m.group(3)))
        .map(m -> new Artifact(m.group(1), m.group(2)));
  }

  public static Optional<Pair<String, String>> getProperty(String line) {
    return Optional.of(PROPERTY)
        .map(p -> p.matcher(line))
        .filter(Matcher::matches)
        .map(m -> Pair.of(m.group(1), m.group(2)));
  }
}
