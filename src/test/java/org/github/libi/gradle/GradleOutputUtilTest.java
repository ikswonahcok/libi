/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.gradle;

import org.github.libi.dgraph.model.Artifact;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradleOutputUtilTest {
  @ParameterizedTest
  @CsvSource({
      "Root project 'root-project-abc', root-project-abc",
      "Project ':main:sub-project-1', :main:sub-project-1",
      "Project ':main:sub-project-2', :main:sub-project-2",
  })
  void shouldExtractProjectNameFromStartProjectSection(String line, String expectedProjectName) {
    var project = GradleOutputUtil.getProjectNameFromStartProjectSection(line);

    assertTrue(project.isPresent());
    assertEquals(expectedProjectName, project.get());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
          " Root project 'root-project-abc'",
          " Project ':main:sub-project-1'",
          "project ':main:sub-project-2'",
          "",
          "':main:sub-project-2'",
          "Project",
          "Project ''",
          "Project ':main:sub-project-2' ",
      })
  void shouldReturnEmptyResultWhenNotStartProjectSection(String line) {
    var project = GradleOutputUtil.getProjectNameFromStartProjectSection(line);

    assertTrue(project.isEmpty());
  }

  @ParameterizedTest
  @CsvSource({
      "project 'root-project-abc', root-project-abc",
      "project ':main:sub-project-1' (*), :main:sub-project-1"
  })
  void shouldExtractProjectDependencyInTree(String line, String expectedProjectName) {
    var project = GradleOutputUtil.getProjectDependencyInTree(line);

    assertTrue(project.isPresent());
    assertEquals(expectedProjectName, project.get());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
          "'root-project-abc'",
          ":main:sub-project-1",
          "project ':main:sub-project-1' (c)",
          "",
          "project ''",
          "project"
      })
  void shouldReturnEmptyResultWhenNotProjectDependencyInTree(String line) {
    var project = GradleOutputUtil.getProjectDependencyInTree(line);

    assertTrue(project.isEmpty());
  }

  @ParameterizedTest
  @CsvSource({
      "group:name, group:name",
      "group:name:1.2.3, group:name",
      "group:name:1.2.3 -> 2.3.4, group:name",
      "group:name:1.2.3 (*), group:name",
      "group:name:1.2.3 -> 2.3.4 (*), group:name",
      "group.org:name.subname:1.2.3 (*), group.org:name.subname",
      "group.org:name.subname2 -> 1.2.3-SNAPSHOT, group.org:name.subname2"
  })
  void shouldExtractArtifactDependencyInTree(String line, String artifactId) {
    var project = GradleOutputUtil.getArtifactDependencyInTree(line);
    var artifact = new Artifact(artifactId);

    assertTrue(project.isPresent());
    assertEquals(artifact, project.get());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
          "group:",
          ":name",
          " group:name",
          "group:name:1.2.3 (c)"
      })
  void shouldReturnEmptyResultWhenNotArtifactDependencyInTree(String line) {
    var project = GradleOutputUtil.getArtifactDependencyInTree(line);

    assertTrue(project.isEmpty());
  }
}