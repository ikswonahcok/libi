/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.gradle;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.DependencyGraph;
import org.github.libi.dgraph.model.Project;
import org.github.libi.interfaces.CommandOutputService;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Gatherer;
import java.util.stream.Stream;

import static org.github.libi.gradle.GradleCommandsUtil.gradleCommandsForAllProjects;

@Slf4j
@Service
@RequiredArgsConstructor
public class GradleService {

  private final GradleProcessService gradleProcessService;
  private final CommandOutputService commandOutputService;

  public DependencyGraph buildDependencyGraphUsingGradlew(Set<String> dirs) {
    var graph = new DependencyGraph();
    dirs.stream().map(File::new).forEach(file -> addDependencyRecursive(file, graph, 3));
    return graph;
  }

  public Stream<String> getGradlewProjectsOutput(File dir) {
    return gradleProcessService.runGradleCommands(List.of("projects"), dir);
  }

  public Stream<String> getGradlewDependenciesOutput(List<Project> projects) {
    return gradleProcessService.runGradleCommands(gradleCommandsForAllProjects(projects, "dependencies"),
        projects.getFirst().getDir());
  }

  public List<Project> getProjects(File dir) {
    var listener = new ProjectsTreeLineListener();
    var treeReader = new GradleCommandTreeReader(listener);
    try (var lines = getGradlewProjectsOutput(dir)) {
      treeReader.readLines(lines);
    }
    listener.getProjects().forEach(project -> project.setDir(dir));
    return listener.getProjects();
  }

  public void scanDependencies(List<Project> projects, DependencyGraph graph,
                               Map<String, Artifact> project2Artifact) {
    var listener = new DGraphTreeLineListener(graph, commandOutputService);
    var treeReader = new GradleCommandTreeReader(listener);
    listener.setProjectName2ArtifactDict(project2Artifact);
    try (var output = getGradlewDependenciesOutput(projects)) {
      treeReader.readLines(output);
    }
  }

  public Map<String, Artifact> getArtifacts(List<Project> projects) {
    var properties = getProperties(projects);
    return properties.entrySet().stream()
        .map(e -> Pair.of(e.getKey(), new Artifact(e.getValue().get("group"), e.getValue().get("name"))))
        .collect(Collectors.toMap(Pair::getKey, Pair::getValue));
  }

  public Map<String, Map<String, String>> getProperties(List<Project> projects) {
    if (projects.isEmpty()) {
      return Collections.emptyMap();
    }

    try (var lines = gradleProcessService.runGradleCommands(gradleCommandsForAllProjects(projects, "properties"),
        projects.getFirst().getDir())) {
      return lines.gather(Gatherer.<String, PropertiesProcessingState, PropertiesProcessingState>ofSequential(
              PropertiesProcessingState::new, (state, l, d) -> {
                GradleOutputUtil.getProjectNameFromStartProjectSection(l).ifPresentOrElse(
                    projectName -> {
                      if (state.getProjectName() != null) {
                        log.info("Processing properties for project {}", state.getProjectName());
                        d.push(state.clone());
                      }
                      state.changeProject(projectName);
                    }, () -> GradleOutputUtil.getProperty(l)
                        .ifPresent(p -> state.getProperties().put(p.getKey(), p.getValue()))
                );
                return true;
              }, (state, d) -> d.push(state.clone())))
          .filter(s -> containsMatchingProject(projects, s))
          .collect(
              Collectors.toMap(PropertiesProcessingState::getProjectName, PropertiesProcessingState::getProperties));
    }
  }

  private boolean containsMatchingProject(List<Project> projects, PropertiesProcessingState state) {
    return projects.stream().anyMatch(pr -> pr.getName().equals(state.getProjectName()));
  }

  private void addDependencyRecursive(File dir, DependencyGraph graph, int level) {
    if (level == 0 || !dir.exists() || !dir.isDirectory()) {
      return;
    }

    var gradlewFile = new File(dir, "gradlew");
    if (gradlewFile.exists()) {
      addDependency(dir, graph);
    } else {
      Stream.of(dir.listFiles()).sorted(Comparator.comparing(File::getName)).forEach(subDir -> {
        if (subDir.isDirectory()) {
          addDependencyRecursive(subDir, graph, level - 1);
        }
      });
    }
  }

  private void addDependency(File dir, DependencyGraph graph) {
    commandOutputService.printInfo("Processing gradle project in directory %s".formatted(dir.getPath()));
    var projects = getProjects(dir);
    var project2Artifact = new HashMap<>(getArtifacts(projects));
    scanDependencies(projects, graph, project2Artifact);
  }

  @Getter
  @Setter
  private static class PropertiesProcessingState {
    String projectName;
    Map<String, String> properties = new LinkedHashMap<>();

    void changeProject(String projectName) {
      setProjectName(projectName);
      properties = new LinkedHashMap<>();
    }

    public PropertiesProcessingState clone() {
      var cloned = new PropertiesProcessingState();
      cloned.setProjectName(projectName);
      cloned.setProperties(new LinkedHashMap<>(properties));
      return cloned;
    }
  }
}
