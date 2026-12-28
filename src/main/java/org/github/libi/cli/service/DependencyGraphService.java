/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.cli.service;

import lombok.RequiredArgsConstructor;
import org.github.libi.dgraph.model.DependencyGraph;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
public class DependencyGraphService {

  private final AtomicReference<DependencyGraph> workingGraph = new AtomicReference<>();

  public void setWorkingGraph(DependencyGraph graph) {
    this.workingGraph.set(graph);
  }

  public DependencyGraph getWorkingGraph() {
    return workingGraph.get();
  }
}
