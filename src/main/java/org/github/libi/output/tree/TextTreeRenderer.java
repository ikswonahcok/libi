/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.output.tree;

import lombok.Builder;
import org.github.libi.services.dgraph.DependencyGraph;
import org.github.libi.services.libiel.VerticeSet;

import java.io.PrintWriter;

public interface TextTreeRenderer {

  void renderTree(PrintWriter writer, DependencyGraph graph, VerticeSet vs, Settings settings);

  @Builder
  record Settings(
      boolean compacted,
      boolean reversed,
      boolean transitive) {

  }
}
