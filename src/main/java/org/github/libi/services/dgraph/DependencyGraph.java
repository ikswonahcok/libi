/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

import lombok.Getter;
import org.jgrapht.Graph;
import org.jgrapht.Graphs;
import org.jgrapht.graph.AsSubgraph;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.GraphDelegator;
import org.jgrapht.graph.builder.GraphTypeBuilder;

import java.util.Optional;
import java.util.Set;

@Getter
public class DependencyGraph extends GraphDelegator<Artifact, Dependency> implements Cloneable {

  public DependencyGraph(Graph<Artifact, Dependency> graph) {
    super(graph);
  }

  public DependencyGraph() {
    this(new DefaultDirectedGraph<>(Dependency.class));
  }

  public void addArtifact(Artifact artifact) {
    addVertex(artifact);
  }

  public Dependency addDependency(Artifact source, Artifact target) {
    addVertex(source);
    addVertex(target);
    addEdge(source, target, new Dependency());
    return getEdge(source, target);
  }

  public Optional<Dependency> getDependency(Artifact source, Artifact target) {
    return Optional.ofNullable(getEdge(source, target));
  }

  public DependencyGraph subgraph(Set<Artifact> artifacts) {
    var subgraph = new AsSubgraph<>(this.getDelegate(), artifacts);
    return new DependencyGraph(subgraph);
  }

  @Override
  public DependencyGraph clone() {
    var graphCopy = GraphTypeBuilder
        .forGraph(getDelegate())
        .buildGraph();

    Graphs.addGraph(graphCopy, getDelegate());
    return new DependencyGraph(graphCopy);
  }
}
