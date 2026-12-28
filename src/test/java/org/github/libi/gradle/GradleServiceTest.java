/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.gradle;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.approvej.ApprovalBuilder;
import org.approvej.approve.PathProviders;
import org.github.libi.TestUtil;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.DependencyGraph;
import org.github.libi.dgraph.model.Project;
import org.github.libi.interfaces.CommandOutputService;
import org.github.libi.output.json.GraphJsonSerializationUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static java.util.Map.entry;
import static org.approvej.ApprovalBuilder.approve;
import static org.approvej.approve.PathProviders.nextToTestInSubdirectory;
import static org.github.libi.TestUtil.yamlPrintFormat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GradleServiceTest {

  @Mock
  GradleProcessService gradleProcessService;

  @Mock
  CommandOutputService commandOutputService;

  @InjectMocks
  GradleService gradleService;

  @Test
  void shouldRunGradlewCommands_whenGetGradlewProjectOutput() {
    // Given
    var dir = Mockito.mock(File.class);
    var output = Mockito.mock(Stream.class);

    // When
    when(gradleProcessService.runGradleCommands(List.of("projects"), dir)).thenReturn(output);
    var result = gradleService.getGradlewProjectsOutput(dir);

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
    when(gradleProcessService.runGradleCommands(List.of("dependencies", "project1:dependencies", "project2:dependencies"),
        dir)).thenReturn(output);
    var result = gradleService.getGradlewDependenciesOutput(projects);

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
    when(gradleProcessService.runGradleCommands(
        List.of("properties", ":module:spring-boot-amqp:properties", ":module:spring-boot-data-jdbc:properties"),
        dir)).thenReturn(output);

    // When
    var properties = gradleService.getProperties(projects);

    // Then
    approve(properties)
        .byFile(PathProviders.nextToTestInSubdirectory());
  }

  @Test
  void shouldParseProjectFromGradlewOutput() {
    // Given
    var output = Mockito.mock(Stream.class);
    var dir = Mockito.mock(File.class);
    when(gradleProcessService.runGradleCommands(List.of("projects"), dir)).thenReturn(output);

    // When
    var result = gradleService.getGradlewProjectsOutput(dir);

    // Then
    assertEquals(output, result);
  }

  @Test
  void shouldParseProjectsFromGradlewOutput() {
    // Given
    var output = TestUtil.loadResourceAsLines("gradlew-output/projects.txt");
    var dir = Mockito.mock(File.class);
    when(gradleService.getGradlewProjectsOutput(dir)).thenReturn(output);
    when(dir.getAbsolutePath()).thenReturn("/project/path");

    // When
    var projects = gradleService.getProjects(dir);

    // Then
    approve(projects)
        .printedAs(yamlPrintFormat())
        .byFile(nextToTestInSubdirectory());
  }

  @Test
  void shouldParseDependencies() throws JsonProcessingException {
    // Given
    var output = TestUtil.loadResourceAsLines("gradlew-output/dependencies.txt");
    var project = new Project("test", null);
    var dir = Mockito.mock(File.class);
    project.setDir(dir);
    List<Project> projects = List.of(project);

    when(gradleProcessService.runGradleCommands(List.of("dependencies"), dir)).thenReturn(output);
    var graph = new DependencyGraph();
    var projectToArtifact = Map.ofEntries(
        entry(":core:spring-boot-autoconfigure", new Artifact("org.springframework.boot", "spring-boot-autoconfigure")),
        entry(":core:spring-boot-testcontainers",
            new Artifact("org.springframework.boot", "spring-boot-testcontainers")),
        entry(":core:spring-boot-docker-compose",
            new Artifact("org.springframework.boot", "spring-boot-docker-compose")),
        entry(":module:spring-boot-sql", new Artifact("org.springframework.boot", "spring-boot-sql")),
        entry(":module:spring-boot-jdbc", new Artifact("org.springframework.boot", "spring-boot-jdbc")),
        entry(":module:spring-boot-data-commons", new Artifact("org.springframework.boot", "spring-boot-data-commons")),
        entry(":module:spring-boot-jackson", new Artifact("org.springframework.boot", "spring-boot-jackson")),
        entry(":module:spring-boot-persistence", new Artifact("org.springframework.boot", "spring-boot-persistence")),
        entry(":module:spring-boot-transaction", new Artifact("org.springframework.boot", "spring-boot-transaction")),
        entry(":platform:spring-boot-internal-dependencies",
            new Artifact("org.springframework.boot", "spring-boot-internal-dependencies")),
        entry(":platform:spring-boot-dependencies",
            new Artifact("org.springframework.boot", "spring-boot-dependencies")),
        entry(":core:spring-boot", new Artifact("org.springframework.boot", "spring-boot-build")),
        entry("spring-boot-build", new Artifact("org.springframework.boot", "spring-boot-build")),
        entry(":module:spring-boot-data-jdbc", new Artifact("org.springframework.boot", "spring-boot-data-jdbc")),
        entry(":module:spring-boot-amqp", new Artifact("org.springframework.boot", "spring-boot-amqp"))
    );

    // When
    gradleService.scanDependencies(projects, graph, projectToArtifact);

    // Then
    var stringWriter = new StringWriter();
    GraphJsonSerializationUtil.serializeGraph(graph, stringWriter);
    ObjectMapper mapper = new JsonMapper();
    Object jsonTree = mapper.readValue(stringWriter.toString(), Object.class);
    String prettyJson = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonTree);

    var messageCaptor = ArgumentCaptor.forClass(String.class);
    verify(commandOutputService, times(3)).printInfo(messageCaptor.capture());

    ApprovalBuilder.approve(messageCaptor.getAllValues())
        .named("commandOutput")
        .byFile(nextToTestInSubdirectory());
    approve(prettyJson)
        .byFile(nextToTestInSubdirectory());
  }
}