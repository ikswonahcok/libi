/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.cli;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.github.libi.output.tree.TextTreeRenderer;
import org.github.libi.services.dgraph.*;
import org.github.libi.services.extapp.GraphVizService;
import org.github.libi.services.extapp.ImageViewerService;
import org.github.libi.services.libiel.LibiELService;
import org.jgrapht.Graph;
import org.jgrapht.graph.AsSubgraph;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.shell.core.command.CommandContext;
import org.springframework.shell.core.command.annotation.Argument;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Getter
@Setter
@Component
@RequiredArgsConstructor
public class DependencyGraphCommand {

  private final DependencyGraphService dependencyGraphService;
  private final LibiELService libiELService;
  private final ColorService colorService;
  private final ImageViewerService imageViewerService;
  private final GraphVizService graphVizService;
  private final SpringShellCommandOutputService springShellCommandOutputService;
  private final TextTreeRenderer outputTextTreeRenderer;
  @Value("${spring.shell.interactive.enabled:true}")
  private final boolean interactiveMode;

  @Command("Scan directories to create dependency graph")
  public void scanDir(
      @Argument(index = 0, description = "list of directories to scan") Set<String> dirs,
      @Argument(index = 1, description = "name of the graph") String graph, CommandContext ctx) {
    springShellCommandOutputService.runWithCommandContext(ctx, () -> {
      var dgraph = dependencyGraphService.buildDependencyGraphUsingGradlew(dirs);
      dependencyGraphService.saveGraph(dgraph, new File("graphs/" + graph + ".json"));
    });
  }

  @Command("Load dependency graph")
  public void load(
      @Argument(index = 0, description = "name of the graph") String graph, CommandContext ctx) {
    springShellCommandOutputService.runWithCommandContext(ctx, () -> {
      dependencyGraphService.loadGraph(new File("graphs/" + graph + ".json"));
      if (interactiveMode) {
        ctx.outputWriter().printf(
            "Loaded graph with %d artifacts.\n", dependencyGraphService.getWorkingGraph()
                .vertexSet()
                .size());
      }
    });
  }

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

  @Command("Add function")
  public void function(
      @Argument(index = 0, description = "function name") String name,
      @Argument(index = 1, description = "expression defining function") String expr) {
    libiELService.addFunction(name, expr);
  }

  @Command("List LibiEL functions")
  public void functions(CommandContext ctx) {
    var functions = libiELService.getSortedFunctions();
    var maxWidth = functions.stream()
        .map(f -> f.getSignature().getName().length())
        .max(Integer::compareTo)
        .orElse(0);
    functions.forEach(f -> {
      ctx.outputWriter().printf("%-" + (maxWidth) + "s : ", f.getSignature().getName());
      if (!f.getSignature().getArguments().isEmpty()) {
        ctx.outputWriter().print(f.getSignature().getArguments() + " ");
      }
      ctx.outputWriter().println(f.getDescription());
    });
  }

  @Command("Export as dot file")
  public void diagram(
      @Argument(index = 0, description = "expression selecting artifacts visible on the graph") String expr,
      @Option(defaultValue = "diagram", description = "name of the diagram file") String name,
      @Option boolean show,
      @Option(defaultValue = "100") int maxSize,
      @Option boolean transitive,
      CommandContext ctx) {
    var vs = libiELService.filter(expr);
    Graph<Artifact, Dependency> subgraph = new AsSubgraph<>(
        dependencyGraphService.getWorkingGraph(), new HashSet<>(vs.getArtifacts()));
    ctx.outputWriter().printf("Created diagram with %d artifacts\n", subgraph.vertexSet().size());
    var colorMap = colorService.getColorForVertices(new DependencyGraph(subgraph));
    if (transitive) {
      subgraph = DependencyGraphOps.findTransitiveDependencies(
          dependencyGraphService.getWorkingGraph(), new DependencyGraph(subgraph));
    }
    dependencyGraphService.dotExport(subgraph, new File("diagrams/" + name), colorMap);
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

  @Command("List artifacts")
  public void list(
      @Argument(index = 0, description = "expression selecting artifacts") String expr, CommandContext ctx) {
    var vs = libiELService.filter(expr);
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
      @Option boolean transitive,
      @Option boolean compacted,
      @Option boolean reversed,
      CommandContext ctx) {
    var vs = libiELService.filter(expr);
    outputTextTreeRenderer.renderTree(ctx.outputWriter(), dependencyGraphService.getWorkingGraph(), vs, TextTreeRenderer.Settings.builder()
        .compacted(compacted)
        .reversed(reversed)
        .transitive(transitive)
        .build());
  }

  @Command("Save filtered graph")
  public void save(
      @Argument(index = 0, description = "expression selecting artifacts") String expr,
      @Argument(index = 1, description = "name of the graph") String graph, CommandContext ctx) {
    var vs = libiELService.filter(expr);
    Graph<Artifact, Dependency> subgraph = new AsSubgraph<>(
        dependencyGraphService.getWorkingGraph(), new HashSet<>(vs.getArtifacts()));
    dependencyGraphService.saveGraph(new DependencyGraph(subgraph), new File("graphs/" + graph + ".json"));
  }

  @Command("Count artifacts")
  public void count(
      @Argument(index = 0, description = "expression selecting artifacts") String expr, CommandContext ctx) {
    var vs = libiELService.filter(expr);
    if (interactiveMode) {
      ctx.outputWriter().printf("Found %d artifacts\n", vs.getArtifacts().size());
    } else {
      ctx.outputWriter().print(vs.getArtifacts().size());
    }
  }

  @Command("Topological sort")
  public void tsort(
      @Argument(index = 0, description = "expression selecting artifacts") String expr, CommandContext ctx) {
    var vs = libiELService.filter(expr);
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
