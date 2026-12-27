/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.github.libi.services.libiel.VerticeSet;

import java.util.HashSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class DependencyGraphOps {

  public static DependencyGraph findTransitiveDependencies(DependencyGraph mainGraph,
                                                           DependencyGraph dependencySubgraph) {
    var clonedGraph = mainGraph.clone();
    var toRemove = new HashSet<>(mainGraph.vertexSet());
    toRemove.removeAll(dependencySubgraph.vertexSet());
    toRemove.forEach(removedArtifact -> {
      var inArtifacts = clonedGraph.incomingEdgesOf(removedArtifact).stream()
          .map(clonedGraph::getEdgeSource)
          .collect(Collectors.toSet());
      var outArtifacts = clonedGraph.outgoingEdgesOf(removedArtifact).stream()
          .map(clonedGraph::getEdgeTarget)
          .collect(Collectors.toSet());
      inArtifacts.forEach(inArtifact -> outArtifacts.forEach(
          outArtifact -> addOrUpdateDependency(clonedGraph, inArtifact, removedArtifact, outArtifact)));
      clonedGraph.removeVertex(removedArtifact);
    });

    return new DependencyGraph(clonedGraph);
  }

  public static VerticeSet findArtifactsInCycles(DependencyGraph graph) {
    var operatingGraph = graph.clone();

    var verticesToRemove = operatingGraph.vertexSet().stream()
        .filter(a -> operatingGraph.outDegreeOf(a) == 0 || operatingGraph.inDegreeOf(a) == 0)
        .collect(Collectors.toCollection(HashSet::new));

    while (!verticesToRemove.isEmpty()) {
      var vertexToRemove = verticesToRemove.iterator().next();
      var neighbours = operatingGraph.edgesOf(vertexToRemove).stream()
          .flatMap(d -> Stream.of(operatingGraph.getEdgeSource(d), operatingGraph.getEdgeTarget(d)))
          .filter(Predicate.not(vertexToRemove::equals))
          .collect(Collectors.toSet());
      operatingGraph.removeVertex(vertexToRemove);
      verticesToRemove.remove(vertexToRemove);
      neighbours.stream()
          .filter(v -> isTerminalVertex(operatingGraph, v))
          .forEach(verticesToRemove::add);
    }

    return new VerticeSet(operatingGraph.vertexSet());
  }

  public static boolean isLeaf(DependencyGraph graph, Artifact vertex) {
    return graph.outDegreeOf(vertex) == 0;
  }

  public static boolean isRoot(DependencyGraph graph, Artifact vertex) {
    return graph.inDegreeOf(vertex) == 0;
  }

  public static boolean isTerminalVertex(DependencyGraph graph, Artifact vertex) {
    return isLeaf(graph, vertex) || isRoot(graph, vertex);
  }

  private static void addOrUpdateDependency(DependencyGraph graph, Artifact from, Artifact removed, Artifact to) {
    var depIn = graph.getEdge(from, removed);
    var depOut = graph.getEdge(removed, to);
    var existingDependency = graph.getEdge(from, to);
    var transitiveDep = createTransitiveDependency(depIn, depOut);
    if (existingDependency == null) {
      // add new transitive dependency when no one exists
      graph.addEdge(from, to, transitiveDep);
    } else if (existingDependency.getDist() > transitiveDep.getDist()) {
      // replace existing transitive dependency if the new one is shorter
      graph.removeEdge(from, to);
      graph.addEdge(from, to, transitiveDep);
    }
  }

  private static Dependency createTransitiveDependency(Dependency in, Dependency out) {
    var transitive = new Dependency();
    transitive.setTransitive(true);
    transitive.setDist(1 + in.getDist() + out.getDist());
    return transitive;
  }
}
