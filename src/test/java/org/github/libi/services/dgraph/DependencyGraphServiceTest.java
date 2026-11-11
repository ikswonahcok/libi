/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;

import static org.approvej.ApprovalBuilder.approve;
import static org.approvej.approve.PathProviders.nextToTestInSubdirectory;
import static org.github.libi.services.dgraph.TestUtil.yamlPrintFormat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DependencyGraphServiceTest {

  @Mock
  GradlewService gradlewService;

  @InjectMocks
  DependencyGraphService dependencyGraphService;

  @Test
  void shouldParsePropertiesFromGradlewOutput() {
    // Given
    var output = TestUtil.loadResourceAsLines("gradlew-output/projects.txt");
    var dir = Mockito.mock(File.class);
    when(gradlewService.getGradlewProjectsOutput(dir)).thenReturn(output);
    when(dir.getAbsolutePath()).thenReturn("/project/path");

    // When
    var projects = dependencyGraphService.getProjects(dir);

    // Then
    approve(projects)
        .printedAs(yamlPrintFormat())
        .byFile(nextToTestInSubdirectory());
  }

  @Test
  void shouldParseDependencies() throws JsonProcessingException {
    // Given
    var output = TestUtil.loadResourceAsLines("gradlew-output/dependencies.txt");
    List<Project> projects = Mockito.mock(List.class);
    when(gradlewService.getGradlewDependenciesOutput(projects)).thenReturn(output);
    var graph = new DependencyGraph();
    var projectToArtifact = Map.of(
        "spring-boot-build", new Artifact("org.springframework.boot", "spring-boot-build"),
        ":module:spring-boot-data-jdbc", new Artifact("org.springframework.boot", "spring-boot-data-jdbc"),
        ":module:spring-boot-amqp", new Artifact("org.springframework.boot", "spring-boot-amqp")
    );

    // When
    dependencyGraphService.scanDependencies(projects, graph, projectToArtifact);

    // Then
    var stringWriter = new StringWriter();
    GraphSerializationUtil.serializeGraph(graph, stringWriter);
    ObjectMapper mapper = new JsonMapper();
    Object jsonTree = mapper.readValue(stringWriter.toString(), Object.class);
    String prettyJson = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonTree);

    approve(prettyJson)
        .byFile(nextToTestInSubdirectory());
  }
}