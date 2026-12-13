/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.approvej.ApprovalBuilder;
import org.junit.jupiter.api.AfterEach;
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

import static java.util.Map.entry;
import static org.approvej.ApprovalBuilder.approve;
import static org.approvej.approve.PathProviders.nextToTestInSubdirectory;
import static org.github.libi.services.dgraph.TestUtil.yamlPrintFormat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DependencyGraphServiceTest {

  @Mock
  GradlewService gradlewService;

  @Mock
  CommandOutputService commandOutputService;

  @InjectMocks
  DependencyGraphService dependencyGraphService;

  @AfterEach
  void tearDown() {
    Mockito.verifyNoMoreInteractions(gradlewService, commandOutputService);
  }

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
    dependencyGraphService.scanDependencies(projects, graph, projectToArtifact);

    // Then
    var stringWriter = new StringWriter();
    GraphSerializationUtil.serializeGraph(graph, stringWriter);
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