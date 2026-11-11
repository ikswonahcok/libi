/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Gatherer;
import java.util.stream.Stream;

import static org.github.libi.services.dgraph.GradleCommandsUtil.gradleCommandsForAllProjects;

@Slf4j
@Service
@RequiredArgsConstructor
public class GradlewService {

  private final ProcessService processService;

  public Stream<String> getGradlewProjectsOutput(File dir) {
    return processService.runGradleCommands(List.of("projects"), dir);
  }

  public Stream<String> getGradlewDependenciesOutput(List<Project> projects) {
    return processService.runGradleCommands(gradleCommandsForAllProjects(projects, "dependencies"),
        projects.getFirst().getDir());
  }

  public Map<String, Map<String, String>> getProperties(List<Project> projects) {
    if (projects.isEmpty()) {
      return Collections.emptyMap();
    }

    try (var lines = processService.runGradleCommands(gradleCommandsForAllProjects(projects, "properties"),
        projects.getFirst().getDir())) {
      return lines.gather(Gatherer.<String, State, State>ofSequential(State::new, (state, l, d) -> {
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
          .collect(Collectors.toMap(State::getProjectName, State::getProperties));
    }
  }

  private boolean containsMatchingProject(List<Project> projects, State state) {
    return projects.stream().anyMatch(pr -> pr.getName().equals(state.getProjectName()));
  }

  @Getter
  @Setter
  private static class State {
    String projectName;
    Map<String, String> properties = new LinkedHashMap<>();

    void changeProject(String projectName) {
      setProjectName(projectName);
      properties = new LinkedHashMap<>();
    }

    public State clone() {
      var cloned = new State();
      cloned.setProjectName(projectName);
      cloned.setProperties(new LinkedHashMap<>(properties));
      return cloned;
    }
  }
}
