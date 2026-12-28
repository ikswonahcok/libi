/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.dgraph.operation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.github.libi.dgraph.model.DependencyGraph;
import org.github.libi.dgraph.model.VertexSet;

import java.util.Collections;
import java.util.HashSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class VertexSetOperations {

  public static VertexSet id(VertexSet vs, String artifactId) {
    return new VertexSet(
        vs.getById(artifactId)
            .stream()
            .collect(Collectors.toList()));
  }

  public static VertexSet gid(VertexSet vs, String groupId) {
    return new VertexSet(
        vs.getGroupedArtifacts()
            .getOrDefault(groupId, Collections.emptyList()));
  }

  public static VertexSet re(VertexSet vs, String re) {
    var pattern = Pattern.compile(re);
    return new VertexSet(
        vs.getId2artifact().values().stream()
            .filter(a -> pattern.matcher(a.getId()).find())
            .collect(Collectors.toList()));
  }

  public static VertexSet gre(VertexSet vs, String re) {
    var pattern = Pattern.compile(re);
    return new VertexSet(
        vs.getGroupedArtifacts().entrySet().stream()
            .filter(e -> pattern.matcher(e.getKey()).find())
            .flatMap(e -> e.getValue().stream())
            .collect(Collectors.toList()));
  }

  public static VertexSet add(VertexSet vs1, VertexSet vs2) {
    var vertices = new HashSet<>(vs1.getArtifacts());
    vertices.addAll(vs2.getArtifacts());
    return new VertexSet(vertices);
  }

  public static VertexSet subtract(VertexSet vs1, VertexSet vs2) {
    var vertices = new HashSet<>(vs1.getArtifacts());
    vertices.removeAll(vs2.getArtifacts());
    return new VertexSet(vertices);
  }

  public static VertexSet intersect(VertexSet vs1, VertexSet vs2) {
    var vertices = new HashSet<>(vs1.getArtifacts());
    vertices.retainAll(vs2.getArtifacts());
    return new VertexSet(vertices);
  }

  public static VertexSet flowOut(DependencyGraph graph, VertexSet vs) {
    var flow = new DependencyFlow(graph);
    return new VertexSet(flow.flowOutgoing(vs.getArtifacts(), a -> false));
  }

  public static VertexSet flowIn(DependencyGraph graph, VertexSet vs) {
    var flow = new DependencyFlow(graph);
    return new VertexSet(flow.flowIncoming(vs.getArtifacts(), a -> false));
  }

  public static VertexSet directOut(DependencyGraph graph, VertexSet vs) {
    var flow = new DependencyFlow(graph);
    return new VertexSet(flow.directOutgoing(vs.getArtifacts(), a -> false));
  }

  public static VertexSet directIn(DependencyGraph graph, VertexSet vs) {
    var flow = new DependencyFlow(graph);
    return new VertexSet(flow.directIncoming(vs.getArtifacts(), a -> false));
  }

  public static VertexSet flowOutSkipSource(DependencyGraph graph, VertexSet vs) {
    var flow = new DependencyFlow(graph);
    return new VertexSet(flow.flowOutgoing(vs.getArtifacts(), a -> false, false, true));
  }

  public static VertexSet flowInSkipSource(DependencyGraph graph, VertexSet vs) {
    var flow = new DependencyFlow(graph);
    return new VertexSet(flow.flowIncoming(vs.getArtifacts(), a -> false, false, true));
  }

  public static VertexSet directOutSkipSource(DependencyGraph graph, VertexSet vs) {
    var flow = new DependencyFlow(graph);
    return new VertexSet(flow.flowOutgoing(vs.getArtifacts(), a -> false, false, false));
  }

  public static VertexSet directInSkipSource(DependencyGraph graph, VertexSet vs) {
    var flow = new DependencyFlow(graph);
    return new VertexSet(flow.flowIncoming(vs.getArtifacts(), a -> false, false, false));
  }
}
