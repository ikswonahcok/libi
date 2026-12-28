/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.cli;

import lombok.RequiredArgsConstructor;
import org.github.libi.cli.service.DependencyGraphService;
import org.github.libi.cli.service.SpringShellCommandOutputService;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.Dependency;
import org.github.libi.dgraph.model.DependencyGraph;
import org.github.libi.gradle.GradleService;
import org.github.libi.libiel.service.LibiELService;
import org.github.libi.output.json.GraphJsonSerializationUtil;
import org.jgrapht.Graph;
import org.jgrapht.graph.AsSubgraph;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.shell.core.command.CommandContext;
import org.springframework.shell.core.command.annotation.Argument;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class GraphFileCommands {
  private final DependencyGraphService dependencyGraphService;
  private final GradleService gradleService;
  private final LibiELService libiELService;
  private final SpringShellCommandOutputService springShellCommandOutputService;
  @Value("${spring.shell.interactive.enabled:true}")
  private final boolean interactiveMode;

  @Command("Scan directories to create dependency graph")
  public void scanDir(
      @Argument(index = 0, description = "list of directories to scan") Set<String> dirs,
      @Argument(index = 1, description = "name of the graph") String graph, CommandContext ctx) {
    springShellCommandOutputService.runWithCommandContext(ctx, () -> {
      var dgraph = gradleService.buildDependencyGraphUsingGradlew(dirs);
      dependencyGraphService.setWorkingGraph(dgraph);
      GraphJsonSerializationUtil.saveGraph(dgraph, new File("graphs/" + graph + ".json"));
    });
  }

  @Command("Load dependency graph")
  public void load(
      @Argument(index = 0, description = "name of the graph") String graph, CommandContext ctx) {
    springShellCommandOutputService.runWithCommandContext(ctx, () -> {
      var dgraph = GraphJsonSerializationUtil.loadGraph(new File("graphs/" + graph + ".json"));
      dependencyGraphService.setWorkingGraph(dgraph);
      if (interactiveMode) {
        ctx.outputWriter().printf(
            "Loaded graph with %d artifacts.\n", dependencyGraphService.getWorkingGraph()
                .vertexSet()
                .size());
      }
    });
  }

  @Command("Save filtered graph")
  public void save(
      @Argument(index = 0, description = "expression selecting artifacts") String expr,
      @Argument(index = 1, description = "name of the graph") String graph, CommandContext ctx) {
    var vs = libiELService.filter(dependencyGraphService.getWorkingGraph(), expr);
    Graph<Artifact, Dependency> subgraph = new AsSubgraph<>(
        dependencyGraphService.getWorkingGraph(), new HashSet<>(vs.getArtifacts()));
    GraphJsonSerializationUtil.saveGraph(new DependencyGraph(subgraph), new File("graphs/" + graph + ".json"));
  }
}
