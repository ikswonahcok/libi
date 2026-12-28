/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.DependencyGraph;
import org.jspecify.annotations.NonNull;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class TestGraphs {

  public static @NonNull DependencyGraph graphWithoutCycles() {
    DependencyGraph graph = new DependencyGraph();
    var rootArtifact1 = new Artifact("root:artifact-1");
    var rootArtifact2 = new Artifact("root:artifact-2");
    var branchArtifact1 = new Artifact("branch:artifact-1");
    var branchArtifact2 = new Artifact("branch:artifact-2");
    var branchArtifact3 = new Artifact("branch:artifact-3");
    var branchArtifact4 = new Artifact("branch:artifact-4");
    graph.addArtifact(rootArtifact1);
    graph.addArtifact(rootArtifact2);
    graph.addArtifact(branchArtifact1);
    graph.addArtifact(branchArtifact2);
    graph.addArtifact(branchArtifact3);
    graph.addArtifact(branchArtifact4);

    graph.addEdge(rootArtifact1, branchArtifact1);
    graph.addEdge(branchArtifact1, branchArtifact2);
    graph.addEdge(branchArtifact2, branchArtifact3);

    graph.addEdge(rootArtifact2, branchArtifact4);
    graph.addEdge(branchArtifact4, branchArtifact3);

    return graph;
  }

  public static @NonNull DependencyGraph graphWithCycles() {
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

  public static @NonNull DependencyGraph graphWithConnectedCycles() {
    DependencyGraph graph = new DependencyGraph();
    var cycle1Artifact1 = new Artifact("cycle1:artifact-1");
    var cycle1Artifact2 = new Artifact("cycle1:artifact-2");
    var cycle1Artifact3 = new Artifact("cycle1:artifact-3");
    var cycle2Artifact1 = new Artifact("cycle2:artifact-1");
    var cycle2Artifact2 = new Artifact("cycle2:artifact-2");
    var cycle2Artifact3 = new Artifact("cycle2:artifact-3");
    var connectionArtifact1 = new Artifact("connection:artifact-1");
    graph.addArtifact(cycle1Artifact1);
    graph.addArtifact(cycle1Artifact2);
    graph.addArtifact(cycle1Artifact3);
    graph.addArtifact(cycle2Artifact1);
    graph.addArtifact(cycle2Artifact2);
    graph.addArtifact(cycle2Artifact3);
    graph.addArtifact(connectionArtifact1);

    graph.addEdge(cycle1Artifact1, cycle1Artifact2);
    graph.addEdge(cycle1Artifact2, cycle1Artifact3);
    graph.addEdge(cycle1Artifact3, cycle1Artifact1);

    graph.addEdge(cycle2Artifact1, cycle2Artifact2);
    graph.addEdge(cycle2Artifact2, cycle2Artifact3);
    graph.addEdge(cycle2Artifact3, cycle2Artifact1);
    graph.addEdge(cycle1Artifact1, connectionArtifact1);
    graph.addEdge(connectionArtifact1, cycle2Artifact1);

    return graph;
  }
}
