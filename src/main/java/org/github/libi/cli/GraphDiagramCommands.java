/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.cli;

import lombok.RequiredArgsConstructor;
import org.github.libi.cli.service.ColorService;
import org.github.libi.cli.service.DependencyGraphService;
import org.github.libi.cli.service.GraphVizService;
import org.github.libi.cli.service.ImageViewerService;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.Dependency;
import org.github.libi.dgraph.model.DependencyGraph;
import org.github.libi.dgraph.operation.DependencyGraphOperations;
import org.github.libi.libiel.service.LibiELService;
import org.github.libi.output.dot.GraphDotSerializationUtil;
import org.jgrapht.Graph;
import org.jgrapht.graph.AsSubgraph;
import org.springframework.shell.core.command.CommandContext;
import org.springframework.shell.core.command.annotation.Argument;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.HashSet;

@Component
@RequiredArgsConstructor
public class GraphDiagramCommands {

  private final DependencyGraphService dependencyGraphService;
  private final LibiELService libiELService;
  private final ColorService colorService;
  private final ImageViewerService imageViewerService;
  private final GraphVizService graphVizService;

  @Command("Set color for artifacts filtered by expression")
  public void color(
      @Argument(index = 0, description = "color name") String color,
      @Argument(index = 1, description = "expression selecting artifacts to be colored") String expr) {
    colorService.setColor(color, expr);
  }

  @Command("List colors")
  public void colors(CommandContext ctx) {
    var maxWidth = colorService.getColors().keySet().stream()
        .map(String::length)
        .max(Integer::compareTo)
        .orElse(0);
    colorService.getColors().forEach((key, value) ->
        ctx.outputWriter().printf("%-" + maxWidth + "s : \"%s\"\n", key, value));
  }

  @Command("Remove colors settings")
  public void clearColors() {
    colorService.clear();
  }

  @Command("Export as dot file")
  public void diagram(
      @Argument(index = 0, description = "expression selecting artifacts visible on the graph") String expr,
      @Option(defaultValue = "diagram", description = "name of the diagram file") String name,
      @Option boolean show,
      @Option(defaultValue = "100") int maxSize,
      @Option(description = "show dependency distance for missing transitive artifacts") boolean transitive,
      CommandContext ctx) {
    var vs = libiELService.filter(dependencyGraphService.getWorkingGraph(), expr);
    Graph<Artifact, Dependency> subgraph = new AsSubgraph<>(
        dependencyGraphService.getWorkingGraph(), new HashSet<>(vs.getArtifacts()));
    ctx.outputWriter().printf("Created diagram with %d artifacts\n", subgraph.vertexSet().size());
    var colorMap = colorService.getColorForVertices(new DependencyGraph(subgraph));
    if (transitive) {
      subgraph = DependencyGraphOperations.findTransitiveDependencies(
          dependencyGraphService.getWorkingGraph(), new DependencyGraph(subgraph));
    }
    GraphDotSerializationUtil.dotExport(subgraph, new File("diagrams/" + name), colorMap);
    if (show) {
      if (subgraph.vertexSet().size() <= maxSize) {
        if (graphVizService.dotGenPng(new File("diagrams/" + name))) {
          imageViewerService.openInViewer(new File("diagrams/" + name + ".png"));
        }
      } else {
        ctx.outputWriter().println("Diagram too big to show. Generated only dot file.");
      }
    }
  }
}
