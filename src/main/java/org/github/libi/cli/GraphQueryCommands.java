/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.cli;

import lombok.RequiredArgsConstructor;
import org.github.libi.cli.service.DependencyGraphService;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.libiel.service.LibiELService;
import org.github.libi.output.tree.TextTreeRenderer;
import org.jgrapht.graph.AsSubgraph;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.shell.core.command.CommandContext;
import org.springframework.shell.core.command.annotation.Argument;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashSet;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class GraphQueryCommands {

  private final DependencyGraphService dependencyGraphService;
  private final LibiELService libiELService;
  private final TextTreeRenderer outputTextTreeRenderer;
  @Value("${spring.shell.interactive.enabled:true}")
  private final boolean interactiveMode;

  @Command("List artifacts")
  public void list(
      @Argument(index = 0, description = "expression selecting artifacts") String expr, CommandContext ctx) {
    var vs = libiELService.filter(dependencyGraphService.getWorkingGraph(), expr);
    if (interactiveMode) {
      ctx.outputWriter().printf("Found %d artifacts:\n", vs.getArtifacts().size());
    }
    vs.getArtifacts().stream()
        .map(Artifact::getId)
        .sorted()
        .forEach(ctx.outputWriter()::println);
  }

  @Command("Display artifact tree")
  public void tree(
      @Argument(index = 0, description = "expression selecting artifacts") String expr,
      @Option(description = "show dependency distance for missing transitive artifacts") boolean transitive,
      @Option(description = "skip the repeating tree branch") boolean compacted,
      @Option(description = "reverse the tree direction") boolean reversed,
      CommandContext ctx) {
    var vs = libiELService.filter(dependencyGraphService.getWorkingGraph(), expr);
    outputTextTreeRenderer.renderTree(ctx.outputWriter(), dependencyGraphService.getWorkingGraph(), vs, TextTreeRenderer.Settings.builder()
        .compacted(compacted)
        .reversed(reversed)
        .transitive(transitive)
        .build());
  }

  @Command("Count artifacts")
  public void count(
      @Argument(index = 0, description = "expression selecting artifacts") String expr, CommandContext ctx) {
    var vs = libiELService.filter(dependencyGraphService.getWorkingGraph(), expr);
    if (interactiveMode) {
      ctx.outputWriter().printf("Found %d artifacts\n", vs.getArtifacts().size());
    } else {
      ctx.outputWriter().print(vs.getArtifacts().size());
    }
  }

  @Command("Topological sort")
  public void tsort(
      @Argument(index = 0, description = "expression selecting artifacts") String expr, CommandContext ctx) {
    var vs = libiELService.filter(dependencyGraphService.getWorkingGraph(), expr);
    var subgraph = new AsSubgraph<>(
        dependencyGraphService.getWorkingGraph(), new HashSet<>(vs.getArtifacts()));
    var cArtifacts = new TreeSet<>(Comparator.comparing(Artifact::getId));
    subgraph.vertexSet().stream().filter(a -> subgraph.outDegreeOf(a) == 0)
        .forEach(cArtifacts::add);
    while (!cArtifacts.isEmpty()) {
      var cArtifact = cArtifacts.first();
      ctx.outputWriter().println(cArtifact.getId());
      var nb = subgraph.incomingEdgesOf(cArtifact).stream().map(subgraph::getEdgeSource).collect(
          Collectors.toSet());
      subgraph.removeVertex(cArtifact);
      cArtifacts.remove(cArtifact);
      nb.stream().filter(a -> subgraph.outDegreeOf(a) == 0).forEach(cArtifacts::add);
    }
    var remaining = subgraph.vertexSet();
    if (!remaining.isEmpty()) {
      ctx.outputWriter().println(
          "\n !!! WARNING !!! could not sort all artifacts due to cycles. Remaining artifacts :\n");
      remaining.stream()
          .map(Artifact::getId)
          .sorted()
          .forEach(ctx.outputWriter()::println);
    }
  }
}
