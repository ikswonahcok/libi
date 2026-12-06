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
import org.github.libi.cmdtree.GradleCommandTreeReader;

import java.util.Deque;
import java.util.LinkedList;
import java.util.Map;

@Slf4j
@Getter
@Setter
@RequiredArgsConstructor
public class DGraphTreeLineListener implements GradleCommandTreeReader.NewLineListener {

  private final DependencyGraph graph;

  private final Deque<Artifact> artifactStack = new LinkedList<>();

  private Artifact projectArtifact;

  private DependencyCategory currentCategory = null;

  private Map<String, Artifact> projectName2ArtifactDict;

  @Override
  public void onNewLine(int treeLevel, String text) {
    if (treeLevel == 0) {
      GradleOutputUtil.getProjectNameFromStartProjectSection(text)
          .ifPresentOrElse(projectName -> {
            log.info("Processing artifacts for project {}", projectName);
            projectArtifact = projectName2ArtifactDict.get(projectName);
            clearStack(0);
            addArtifact(projectArtifact, treeLevel);
            currentCategory = null;
          }, () -> GradleOutputUtil.getDependencyCategory(text)
              .ifPresentOrElse(c -> {
                currentCategory = c;
                clearStack(1);
              }, () -> {
                if (GradleOutputUtil.isUnknownCategory(text)) {
                  currentCategory = null;
                }
                clearStack(1);
              }));
    } else if (currentCategory != null) {
      clearStack(treeLevel);
      GradleOutputUtil.getProjectDependencyInTree(text)
          .map(projectName2ArtifactDict::get)
          .or(() -> GradleOutputUtil.getArtifactDependencyInTree(text))
          .ifPresent(a -> addArtifact(a, treeLevel));
    }
  }

  public void addArtifact(Artifact artifact, int treeLevel) {
    if (artifactStack.isEmpty()) {
      graph.addArtifact(artifact);
    } else {
      if (treeLevel > artifactStack.size()) {
        log.warn("Can't process full dependency graph for artifact {} in project {}", artifact.getId(), projectArtifact.getId());
      } else {
        graph.addDependency(artifactStack.peekLast(), artifact);
      }
      switch (currentCategory) {
        case COMPILE_CLASSPATH:
          projectArtifact.getCompileDependencies().add(artifact.getId());
          break;
        case RUNTIME_CLASSPATH:
          projectArtifact.getRuntimeDependencies().add(artifact.getId());
          break;
      }
    }
    artifactStack.offer(artifact);
  }

  protected void clearStack(int level) {
    while (artifactStack.size() > level) {
      artifactStack.pollLast();
    }
  }
}
