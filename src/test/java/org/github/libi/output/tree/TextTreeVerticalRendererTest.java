/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.output.tree;

import org.approvej.approve.PathProviders;
import org.github.libi.services.dgraph.DependencyGraph;
import org.github.libi.services.dgraph.GraphSerializationUtil;
import org.github.libi.services.dgraph.TestGraphs;
import org.github.libi.services.libiel.VerticeSet;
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
    DependencyGraph graph = TestGraphs.graphWithCycles();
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