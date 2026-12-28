/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.libiel;

import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.VertexSet;
import org.github.libi.dgraph.operation.DependencyGraphOperations;
import org.jgrapht.graph.AsSubgraph;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class LibiELFunctions implements LibiELComponent {

  @LibiELFunction("find dependency graf roots (Artifact with no incoming dependencies)")
  public VertexSet roots(LibiELVisitorCtx ctx) {
    return new VertexSet(
        ctx.getVertexSet().getArtifacts().stream()
            .filter(a -> ctx.getGraph().inDegreeOf(a) == 0)
            .collect(Collectors.toSet()));
  }

  @LibiELFunction("find dependency graf roots (Artifact with no incoming dependencies)")
  public VertexSet roots(LibiELVisitorCtx ctx, VertexSet vs) {
    var artifacts = vs.getArtifacts();
    var subgraph = new AsSubgraph<>(ctx.getGraph(), new HashSet<>(artifacts));
    return new VertexSet(
        artifacts.stream()
            .filter(a -> subgraph.inDegreeOf(a) == 0)
            .collect(Collectors.toSet()));
  }

  @LibiELFunction("find dependency graf leaves (Artifact with no outgoing dependencies)")
  public VertexSet leaves(LibiELVisitorCtx ctx) {
    return new VertexSet(
        ctx.getVertexSet().getArtifacts().stream()
            .filter(a -> ctx.getGraph().outDegreeOf(a) == 0)
            .collect(Collectors.toSet()));
  }

  @LibiELFunction("find dependency graf leaves (Artifact with no outgoing dependencies)")
  public VertexSet leaves(LibiELVisitorCtx ctx, VertexSet vs) {
    var artifacts = vs.getArtifacts();
    var subgraph = new AsSubgraph<>(ctx.getGraph(), new HashSet<>(artifacts));
    return new VertexSet(
        artifacts.stream()
            .filter(a -> subgraph.outDegreeOf(a) == 0)
            .collect(Collectors.toSet()));
  }

  @LibiELFunction("find dependency graf isolated vertices (Artifact with no dependencies)")
  public VertexSet isolated(LibiELVisitorCtx ctx) {
    return new VertexSet(
        ctx.getVertexSet().getArtifacts().stream()
            .filter(a -> ctx.getGraph().degreeOf(a) == 0)
            .collect(Collectors.toSet()));
  }

  @LibiELFunction("find dependency graf cycles")
  public VertexSet cycles(LibiELVisitorCtx ctx) {
    return DependencyGraphOperations.findArtifactsInCycles(ctx.getGraph());
  }

  @LibiELFunction("get compile dependency")
  public VertexSet compile(LibiELVisitorCtx ctx, VertexSet vs) {
    var allArtifacts = new HashSet<>(vs.getArtifacts());
    vs.getArtifacts().stream()
        .map(Artifact::getCompileDependencies)
        .flatMap(Collection::stream)
        .map(ctx.getVertexSet()::getById)
        .flatMap(Optional::stream)
        .forEach(allArtifacts::add);

    return new VertexSet(allArtifacts);
  }

  @LibiELFunction("get runtime dependency")
  public VertexSet runtime(LibiELVisitorCtx ctx, VertexSet vs) {
    var allArtifacts = new HashSet<>(vs.getArtifacts());
    vs.getArtifacts().stream()
        .map(Artifact::getRuntimeDependencies)
        .flatMap(Collection::stream)
        .map(ctx.getVertexSet()::getById)
        .flatMap(Optional::stream)
        .forEach(allArtifacts::add);

    return new VertexSet(allArtifacts);
  }
}
