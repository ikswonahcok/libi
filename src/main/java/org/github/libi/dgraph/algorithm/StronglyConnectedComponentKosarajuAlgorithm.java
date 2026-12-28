/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.dgraph.algorithm;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.DependencyGraph;

import java.util.*;

import static java.util.stream.Collectors.*;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class StronglyConnectedComponentKosarajuAlgorithm {

  /**
   * Divide provided graph into strongly connected components using Kosaraju-Sharir's algorithm
   * @param graph a graph that we want to divide into components
   * @return artifact sets representing strongly connected components
   */
  public static Collection<Set<Artifact>> findStronglyConnectedComponents(DependencyGraph graph) {
    var visited = new HashSet<Artifact>(graph.vertexSet().size());
    var topologicalOrder = new LinkedList<Artifact>();
    graph.vertexSet().stream()
        .forEach(a -> addOutgoingVertices(a, graph, visited, topologicalOrder));

    var vertexToComponentRoot = new HashMap<Artifact, Artifact>(visited.size());
    topologicalOrder.stream()
        .forEach(a -> setComponentRoot(a, a, graph, vertexToComponentRoot));

    return vertexToComponentRoot.entrySet().stream()
        .collect(groupingBy(Map.Entry::getValue, mapping(Map.Entry::getKey, toSet())))
        .values();
  }

  private static void addOutgoingVertices(Artifact artifact, DependencyGraph graph, HashSet<Artifact> visited,
                                          LinkedList<Artifact> order) {
    if (visited.contains(artifact)) {
      return;
    }
    visited.add(artifact);
    graph.outgoingEdgesOf(artifact).stream()
        .map(graph::getEdgeTarget)
        .forEach(a -> addOutgoingVertices(a, graph, visited, order));
    order.addFirst(artifact);
  }

  private static void setComponentRoot(Artifact artifact, Artifact root, DependencyGraph graph,
                                       HashMap<Artifact, Artifact> componentRoots) {
    if (componentRoots.containsKey(artifact)) {
      return;
    }
    componentRoots.put(artifact, root);
    graph.incomingEdgesOf(artifact).stream()
        .map(graph::getEdgeSource)
        .forEach(a -> setComponentRoot(a, root, graph, componentRoots));
  }
}
