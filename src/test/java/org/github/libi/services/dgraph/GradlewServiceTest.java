/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

import org.approvej.approve.PathProviders;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.util.List;
import java.util.stream.Stream;

import static org.approvej.ApprovalBuilder.approve;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GradlewServiceTest {

  @Mock
  ProcessService processService;

  @InjectMocks
  GradlewService gradlewService;

  @Test
  void shouldRunGradlewCommands_whenGetGradlewProjectOutput() {
    // Given
    var dir = Mockito.mock(File.class);
    var output = Mockito.mock(Stream.class);

    // When
    when(processService.runGradleCommands(List.of("projects"), dir)).thenReturn(output);
    var result = gradlewService.getGradlewProjectsOutput(dir);

    // Then
    assertEquals(output, result);
  }

  @Test
  void shouldRunGradlewCommands_whenGetGradlewDependenciesOutput() {
    // Given
    var dir = Mockito.mock(File.class);
    var rootProject = new Project("root", null);
    rootProject.setDir(dir);
    var projects = List.of(
        rootProject,
        new Project("project1", rootProject),
        new Project("project2", rootProject)
    );
    var output = Mockito.mock(Stream.class);

    // When
    when(processService.runGradleCommands(List.of("dependencies", "project1:dependencies", "project2:dependencies"),
        dir)).thenReturn(output);
    var result = gradlewService.getGradlewDependenciesOutput(projects);

    // Then
    assertEquals(output, result);
  }

  @Test
  void shouldParsePropertiesFromGradlewOutput() {
    // Given
    var output = TestUtil.loadResourceAsLines("gradlew-output/properties.txt");
    var rootProject = new Project("spring-boot-build", null);
    var dir = Mockito.mock(File.class);
    rootProject.setDir(dir);
    var projects = List.of(
        rootProject,
        new Project(":module:spring-boot-amqp", rootProject),
        new Project(":module:spring-boot-data-jdbc", rootProject)
    );
    when(processService.runGradleCommands(
        List.of("properties", ":module:spring-boot-amqp:properties", ":module:spring-boot-data-jdbc:properties"),
        dir)).thenReturn(output);

    // When
    var properties = gradlewService.getProperties(projects);

    // Then
    approve(properties)
        .byFile(PathProviders.nextToTestInSubdirectory());
  }

  @Test
  void shouldParseProjectFromGradlewOutput() {
    // Given
    var output = Mockito.mock(Stream.class);
    var dir = Mockito.mock(File.class);
    when(processService.runGradleCommands(List.of("projects"), dir)).thenReturn(output);

    // When
    var result = gradlewService.getGradlewProjectsOutput(dir);

    // Then
    assertEquals(output, result);
  }
}