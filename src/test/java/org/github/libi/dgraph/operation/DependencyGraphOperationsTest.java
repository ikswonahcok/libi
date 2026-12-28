/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.dgraph.operation;

import org.approvej.approve.PathProviders;
import org.github.libi.TestGraphs;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.DependencyGraph;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.approvej.ApprovalBuilder.approve;

class DependencyGraphOperationsTest {

  @ParameterizedTest
  @MethodSource("graphSource")
  void shouldFindCycles(String name, DependencyGraph graph) {
    var artifactsInCycles = DependencyGraphOperations.findArtifactsInCycles(graph).getArtifacts().stream()
        .map(Artifact::getId)
        .sorted().toList();

    approve(artifactsInCycles)
        .named(name)
        .byFile(PathProviders.nextToTestInSubdirectory());
  }

  @ParameterizedTest
  @MethodSource("graphSource")
  void shouldFindCycleGroups(String name, DependencyGraph graph) {
    var artifactsInCycles = DependencyGraphOperations.findCycleGroups(graph).stream()
        .map(g -> g.getArtifacts().stream()
            .map(Artifact::getId)
            .sorted()
            .toList())
        .sorted(Comparator.comparing(List::getFirst))
        .toList();


    approve(artifactsInCycles)
        .named(name)
        .byFile(PathProviders.nextToTestInSubdirectory());
  }

  static Stream<Arguments> graphSource() {
    return Stream.of(
        Arguments.of("graphWithoutCycles", TestGraphs.graphWithoutCycles()),
        Arguments.of("graphWithCycles", TestGraphs.graphWithCycles()),
        Arguments.of("graphWithConnectedCycles", TestGraphs.graphWithConnectedCycles()));
  }
}