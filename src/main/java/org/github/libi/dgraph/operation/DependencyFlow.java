/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.dgraph.operation;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.Dependency;
import org.github.libi.dgraph.model.DependencyGraph;
import org.jgrapht.Graph;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

@Getter
@Setter
@RequiredArgsConstructor
public class DependencyFlow {
  private final Graph<Artifact, Dependency> graph;

  public DependencyFlow(DependencyGraph graph) {
    this.graph = graph;
  }

  public Set<Artifact> flowOutgoing(Collection<Artifact> artifacts, Predicate<Artifact> stopCondition) {
    return flowOutgoing(artifacts, stopCondition, true, true);
  }

  public Set<Artifact> directOutgoing(Collection<Artifact> artifacts, Predicate<Artifact> stopCondition) {
    return flowOutgoing(artifacts, stopCondition, true, false);
  }

  public Set<Artifact> flowOutgoing(Collection<Artifact> artifacts, Predicate<Artifact> stopCondition,
                                    boolean includeSourceArtifacts, boolean fullFlow) {
    Set<Artifact> visited = new HashSet<>();
    Set<Artifact> toCheck = new HashSet<>(artifacts);
    Set<Artifact> ignoreFirstTime = new HashSet<>(artifacts);
    while (!toCheck.isEmpty()) {
      var current = toCheck.iterator().next();
      toCheck.remove(current);
      if (includeSourceArtifacts || !ignoreFirstTime.contains(current)) {
        visited.add(current);
      }
      filteredOutgoingArtifacts(current, visited, stopCondition)
          .forEach(a -> {
            if (fullFlow) {
              toCheck.add(a);
            } else {
              visited.add(a);
            }
            ignoreFirstTime.remove(a);
          });
    }
    return visited;
  }

  public Set<Artifact> flowIncoming(Collection<Artifact> artifacts, Predicate<Artifact> stopCondition) {
    return flowIncoming(artifacts, stopCondition, true, true);
  }

  public Set<Artifact> directIncoming(Collection<Artifact> artifacts, Predicate<Artifact> stopCondition) {
    return flowIncoming(artifacts, stopCondition, true, false);
  }

  public Set<Artifact> flowIncoming(Collection<Artifact> artifacts, Predicate<Artifact> stopCondition,
                                    boolean includeSourceArtifacts, boolean fullFlow) {
    Set<Artifact> visited = new HashSet<>();
    Set<Artifact> toCheck = new HashSet<>(artifacts);
    Set<Artifact> ignoreFirstTime = new HashSet<>(artifacts);
    while (!toCheck.isEmpty()) {
      var current = toCheck.iterator().next();
      toCheck.remove(current);
      if (includeSourceArtifacts || !ignoreFirstTime.contains(current)) {
        visited.add(current);
      }
      filteredIncomingArtifacts(current, visited, stopCondition)
          .forEach(a -> {
            if (fullFlow) {
              toCheck.add(a);
            } else {
              visited.add(a);
            }
            ignoreFirstTime.remove(a);
          });
    }
    return visited;
  }

  private Stream<Artifact> filteredOutgoingArtifacts(Artifact from, Set<Artifact> visited,
                                                     Predicate<Artifact> stopCondition) {
    return graph.outgoingEdgesOf(from).stream()
        .map(graph::getEdgeTarget)
        .filter(Predicate.not(stopCondition))
        .filter(Predicate.not(visited::contains));
  }

  private Stream<Artifact> filteredIncomingArtifacts(Artifact to, Set<Artifact> visited,
                                                     Predicate<Artifact> stopCondition) {
    return graph.incomingEdgesOf(to).stream()
        .map(graph::getEdgeSource)
        .filter(Predicate.not(stopCondition))
        .filter(Predicate.not(visited::contains));
  }
}
