/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.gradle;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.DependencyCategory;
import org.github.libi.dgraph.model.DependencyGraph;
import org.github.libi.interfaces.CommandOutputService;

import java.util.Deque;
import java.util.LinkedList;
import java.util.Map;
import java.util.Optional;

@Getter
@Setter
@RequiredArgsConstructor
public class DGraphTreeLineListener implements GradleCommandTreeReader.NewLineListener {

  private final DependencyGraph graph;
  private final CommandOutputService commandOutputService;

  private final Deque<Artifact> artifactStack = new LinkedList<>();
  private Artifact projectArtifact;
  private DependencyCategory currentCategory = null;
  private Map<String, Artifact> projectName2ArtifactDict;

  @Override
  public void onNewLine(int treeLevel, String text) {
    if (treeLevel == 0) {
      GradleOutputUtil.getProjectNameFromStartProjectSection(text)
          .ifPresentOrElse(this::startProject, () -> tryToStartDependencyCategory(text));
    } else if (currentCategory != null) {
      tryToAddDependencyInTree(treeLevel, text);
    }
  }

  private void startProject(String projectName) {
    projectArtifact = projectName2ArtifactDict.get(projectName);
    if (projectArtifact == null) {
      commandOutputService.printError("Can't find artifact for project %s".formatted(projectName));
    } else {
      commandOutputService.printInfo(
          "Processing artifacts for project %s artifact %s".formatted(projectName, projectArtifact.getId()));
    }
    clearStack(0);
    graph.addArtifact(projectArtifact);
    currentCategory = null;
  }

  private void tryToStartDependencyCategory(String text) {
    GradleOutputUtil.getDependencyCategory(text)
        .ifPresentOrElse(c -> {
          currentCategory = c;
          clearStack(0);
        }, () -> {
          if (GradleOutputUtil.isUnknownCategory(text)) {
            currentCategory = null;
          }
          clearStack(0);
        });
  }

  private void tryToAddDependencyInTree(int treeLevel, String text) {
    clearStack(treeLevel - 1);
    GradleOutputUtil.getProjectDependencyInTree(text)
        .map(this::getProjectArtifact)
        .or(() -> GradleOutputUtil.getArtifactDependencyInTree(text))
        .ifPresent(a -> addArtifact(a, treeLevel));
  }

  private Artifact getProjectArtifact(String project) {
    return Optional.ofNullable(project)
        .map(projectName2ArtifactDict::get)
        .orElseGet(() -> {
          commandOutputService.printError("Can't find artifact for project %s".formatted(project));
          return null;
        });
  }

  private void addArtifact(Artifact artifact, int treeLevel) {
    if (artifactStack.isEmpty()) {
      graph.addDependency(projectArtifact, artifact);
    } else {
      if (treeLevel - 1 != artifactStack.size()) {
        commandOutputService.printError(
            "Can't process full dependency graph for artifact %s in project %s".formatted(artifact.getId(),
                projectArtifact.getId()));
      } else {
        graph.addDependency(artifactStack.peekLast(), artifact);
      }
    }
    switch (currentCategory) {
      case COMPILE_CLASSPATH:
        projectArtifact.getCompileDependencies().add(artifact.getId());
        break;
      case RUNTIME_CLASSPATH:
        projectArtifact.getRuntimeDependencies().add(artifact.getId());
        break;
    }
    artifactStack.offer(artifact);
  }

  protected void clearStack(int level) {
    while (artifactStack.size() > level) {
      artifactStack.pollLast();
    }
  }
}
