/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

import org.approvej.approve.PathProviders;
import org.junit.jupiter.api.Test;

import static org.approvej.ApprovalBuilder.approve;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependencyGraphOpsTest {

  @Test
  void shouldFindCycles() {
    var graph = TestGraphs.graphWithCycles();
    var artifactsInCycles = DependencyGraphOps.findArtifactsInCycles(graph).getArtifacts().stream()
        .map(Artifact::getId)
        .sorted().toList();


    approve(artifactsInCycles)
        .byFile(PathProviders.nextToTestInSubdirectory());
  }

  @Test
  void shouldFindNoCycles() {
    var graph = TestGraphs.graphWithoutCycles();
    var artifactsInCycles = DependencyGraphOps.findArtifactsInCycles(graph).getArtifacts();

    assertTrue(artifactsInCycles.isEmpty());
  }
}