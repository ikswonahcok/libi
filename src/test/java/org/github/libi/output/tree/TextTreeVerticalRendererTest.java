/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.output.tree;

import org.approvej.approve.PathProviders;
import org.github.libi.services.dgraph.Artifact;
import org.github.libi.services.dgraph.DependencyGraph;
import org.github.libi.services.dgraph.GraphSerializationUtil;
import org.github.libi.services.libiel.VerticeSet;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Set;
import java.util.stream.Stream;

import static java.util.stream.IntStream.range;
import static org.approvej.ApprovalBuilder.approve;

class TextTreeVerticalRendererTest {

  DependencyGraph workingGraph = GraphSerializationUtil.loadGraph(
      TextTreeVerticalRendererTest.class.getClassLoader().getResourceAsStream("graphs/spring-boot-4-1-1.json"));

  TextTreeVerticalRenderer outputTextTreeVerticalRenderer = new TextTreeVerticalRenderer();

  @ParameterizedTest
  @MethodSource("allSettings")
  void shouldRenderCorrectTree(boolean transitive, boolean reversed, boolean compacted) {
    var stringWriter = new StringWriter();
    var printWriter = new PrintWriter(stringWriter);
    var vertices = workingGraph.vertexSet().stream()
        .filter(v -> Set.of(
            "org.springframework.boot:spring-boot-deployment-system-tests",
            "ch.qos.logback:logback-classic",
            "org.slf4j:slf4j-api",
            "com.redis:testcontainers-redis",
            "org.testcontainers:testcontainers",
            "com.fasterxml.jackson.core:jackson-annotations",
            "org.apache.commons:commons-compress",
            "org.springframework.boot:spring-boot-antlib",
            "org.apache.ant:ant",
            "org.springframework.boot:spring-boot-internal-dependencies",
            "org.springframework.boot:spring-boot-dependencies",
            "org.springframework.boot:spring-boot-loader",
            "org.springframework:spring-core",
            "org.springframework.boot:spring-boot-loader-tools",
            "net.java.dev.jna:jna",
            "com.fasterxml.jackson:jackson-bom",
            "com.google.protobuf:protobuf-bom"
        ).contains(v.getId()))
        .toList();
    outputTextTreeVerticalRenderer.renderTree(printWriter, workingGraph, new VerticeSet(vertices),
        TextTreeRenderer.Settings.builder()
            .transitive(transitive)
            .reversed(reversed)
            .compacted(compacted)
            .build());

    approve(stringWriter.toString())
        .named(
            (transitive ? "Transitive" : "NonTransitive") +
                (reversed ? "Reversed" : "NonReversed") +
                (compacted ? "Compacted" : "NonCompacted")
        )
        .byFile(PathProviders.nextToTestInSubdirectory());
  }

  @ParameterizedTest
  @MethodSource("allSettings")
  void shouldDetectOmittedArtifacts(boolean transitive, boolean reversed, boolean compacted) {
    DependencyGraph graph = createGraphWithCycles();
    var stringWriter = new StringWriter();
    var printWriter = new PrintWriter(stringWriter);

    outputTextTreeVerticalRenderer.renderTree(printWriter, graph, new VerticeSet(graph.vertexSet()),
        TextTreeRenderer.Settings.builder()
            .transitive(transitive)
            .reversed(reversed)
            .compacted(compacted)
            .build());

    approve(stringWriter.toString())
        .named(
            (transitive ? "Transitive" : "NonTransitive") +
                (reversed ? "Reversed" : "NonReversed") +
                (compacted ? "Compacted" : "NonCompacted")
        )
        .byFile(PathProviders.nextToTestInSubdirectory());
  }

  private static @NonNull DependencyGraph createGraphWithCycles() {
    DependencyGraph graph = new DependencyGraph();
    var cycleArtifact1 = new Artifact("cycle:artifact-1");
    var cycleArtifact2 = new Artifact("cycle:artifact-2");
    var cycleArtifact3 = new Artifact("cycle:artifact-3");
    var rootArtifact1 = new Artifact("root:artifact-1");
    var rootArtifact2 = new Artifact("root:artifact-2");
    var branchArtifact1 = new Artifact("branch:artifact-1");
    var branchArtifact2 = new Artifact("branch:artifact-2");
    var branchArtifact3 = new Artifact("branch:artifact-3");
    var branchArtifact4 = new Artifact("branch:artifact-4");
    var subCycleArtifact1 = new Artifact("sub-cycle:artifact-1");
    var subCycleArtifact2 = new Artifact("sub-cycle:artifact-2");
    var subCycleArtifact3 = new Artifact("sub-cycle:artifact-3");
    graph.addArtifact(cycleArtifact1);
    graph.addArtifact(cycleArtifact2);
    graph.addArtifact(cycleArtifact3);
    graph.addArtifact(rootArtifact1);
    graph.addArtifact(rootArtifact2);
    graph.addArtifact(branchArtifact1);
    graph.addArtifact(branchArtifact2);
    graph.addArtifact(branchArtifact3);
    graph.addArtifact(branchArtifact4);
    graph.addArtifact(subCycleArtifact1);
    graph.addArtifact(subCycleArtifact2);
    graph.addArtifact(subCycleArtifact3);

    graph.addEdge(cycleArtifact1, cycleArtifact2);
    graph.addEdge(cycleArtifact2, cycleArtifact3);
    graph.addEdge(cycleArtifact3, cycleArtifact1);

    graph.addEdge(rootArtifact1, branchArtifact1);
    graph.addEdge(rootArtifact1, subCycleArtifact2);
    graph.addEdge(branchArtifact1, branchArtifact2);
    graph.addEdge(branchArtifact2, subCycleArtifact1);
    graph.addEdge(subCycleArtifact1, subCycleArtifact2);
    graph.addEdge(subCycleArtifact2, subCycleArtifact3);
    graph.addEdge(subCycleArtifact3, subCycleArtifact1);
    graph.addEdge(subCycleArtifact2, branchArtifact3);

    graph.addEdge(rootArtifact2, branchArtifact4);

    return graph;
  }

  static Stream<Arguments> allSettings() {
    return allBooleanCombinations(3);
  }

  static Stream<Arguments> allBooleanCombinations(int count) {
    return range(0, 1 << count)
        .mapToObj(bm -> Arguments.from(
            range(0, count)
                .mapToObj(i -> (bm & (1 << i)) != 0)
                .toList().reversed()));
  }
}