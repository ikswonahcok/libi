/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.output.tree;

import org.github.libi.services.dgraph.Artifact;
import org.github.libi.services.dgraph.Dependency;
import org.github.libi.services.dgraph.DependencyGraph;
import org.github.libi.services.dgraph.DependencyGraphOps;
import org.github.libi.services.libiel.VerticeSet;
import org.jgrapht.Graph;
import org.jgrapht.graph.AsSubgraph;
import org.springframework.stereotype.Component;

import java.io.PrintWriter;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static java.util.Comparator.comparing;

@Component
public class TextTreeVerticalRenderer implements TextTreeRenderer {

  @Override
  public void renderTree(PrintWriter writer, DependencyGraph graph, VerticeSet vs, Settings settings) {
    var artifacts = vs.getArtifacts();
    var subgraph = createSubgraph(graph, vs, settings);
    var context = new RenderContext(
        writer, Collections.emptyList(), null, subgraph, new HashSet<>(), settings);
    var roots = getRoots(context, artifacts);
    var allRenderedArtifacts = new HashSet<Artifact>();
    toPathItems(context, null, roots).forEach(r -> renderSingleTree(context, r, allRenderedArtifacts));
    printOmittedArtifactsWarningIfNeeded(context, allRenderedArtifacts, vs);
  }

  private void renderSingleTree(RenderContext mainContext, TreePathItem root, Set<Artifact> allRenderedArtifacts) {
    var treeContext = new RenderContext(
        mainContext.writer(), Collections.emptyList(), root, mainContext.graph(), new HashSet<>(),
        mainContext.settings());
    renderArtifact(treeContext);
    allRenderedArtifacts.addAll(treeContext.visited());
  }

  private void printOmittedArtifactsWarningIfNeeded(RenderContext context, Set<Artifact> allRenderedArtifacts,
                                                    VerticeSet vs) {
    var omittedCount = vs.getArtifacts().size() - allRenderedArtifacts.size();
    if (omittedCount != 0) {
      context.writer().println(
          "\nWARNING: Not all artifacts are reachable from the roots due to cycles, %d artifacts were omitted:"
              .formatted(omittedCount));
      vs.getArtifacts().stream()
          .filter(Predicate.not(allRenderedArtifacts::contains))
          .map(Artifact::getId)
          .sorted()
          .forEach(context.writer()::println);
    }
  }

  private List<Artifact> getRoots(RenderContext context, Collection<Artifact> artifacts) {
    return artifacts.stream()
        .filter(isRootPredicate(context))
        .sorted(comparing(Artifact::getId))
        .toList();
  }

  private Graph<Artifact, Dependency> createSubgraph(DependencyGraph graph, VerticeSet vs, Settings settings) {
    var subgraph = new AsSubgraph<>(graph, new HashSet<>(vs.getArtifacts()));
    if (settings.transitive()) {
      return DependencyGraphOps.findTransitiveDependencies(graph, new DependencyGraph(subgraph));
    } else {
      return subgraph;
    }
  }

  private void renderArtifact(RenderContext context) {
    var newTreePath = Stream.concat(context.treePath().stream(), Stream.of(context.currentTreePathItem())).toList();
    if (context.currentTreePathItem().artifact() != null && context.treePath().stream()
        .map(TreePathItem::artifact)
        .anyMatch(context.currentTreePathItem().artifact()::equals)) {
      printTreeStructure(context.childContext(newTreePath, null));
      context.writer().println("{CYCLE} " + context.currentTreePathItem().artifact().getId());
    } else {
      printTreeStructure(context);
      context.writer().println(context.currentTreePathItem().artifact().getId());
      if (shouldBeCompacted(context)) {
        printTreeStructure(context.childContext(newTreePath, null));
        context.writer().println("{COMPACTED}");
      } else {
        context.visited().add(context.currentTreePathItem().artifact());
        renderChildArtifacts(context, newTreePath);
      }
      printEmptyAfterAfterRootIfNeeded(context);
    }
  }

  private boolean shouldBeCompacted(RenderContext context) {
    return context.settings().compacted() &&
        !getChildArtifacts(context).isEmpty() &&
        context.visited().contains(context.currentTreePathItem().artifact());
  }

  private void printEmptyAfterAfterRootIfNeeded(RenderContext context) {
    if (context.treePath().isEmpty() && !context.currentTreePathItem().isLast()) {
      context.writer().println();
    }
  }

  private void renderChildArtifacts(RenderContext context, List<TreePathItem> treePath) {
    toPathItems(context, context.currentTreePathItem().artifact(),
        getChildArtifacts(context).stream()
            .map(getChildArtifactFunction(context))
            .sorted(comparing(Artifact::getId))
            .toList())
        .forEach(child -> renderArtifact(context.childContext(treePath, child)));
  }

  private void printTreeStructure(RenderContext context) {
    IntStream.range(1, context.treePath().size())
        .forEach(i -> {
          if (context.treePath().get(i).isLast()) {
            context.writer().print("      ");
          } else {
            context.writer().print("|     ");
          }
        });
    if (!context.treePath().isEmpty()) {
      if (context.currentTreePathItem() == null || context.currentTreePathItem().isLast()) {
        context.writer().print("\\");
      } else {
        context.writer().print("+");
      }
      if (context.currentTreePathItem() != null && context.currentTreePathItem().transitive()) {
        var format = context.settings().reversed() ? "<~%d~ " : "~%d~> ";
        context.writer().print(format.formatted(context.currentTreePathItem().dist()));
      } else {
        if (context.settings().reversed()) {
          context.writer().print("<--- ");
        } else {
          context.writer().print("---> ");
        }
      }
    }
  }

  private List<TreePathItem> toPathItems(RenderContext context, Artifact sourceArtifact,
                                         List<Artifact> artifacts) {
    return IntStream.range(0, artifacts.size())
        .mapToObj(i -> {
          if (sourceArtifact != null) {
            var vertex = getDependency(context, sourceArtifact, artifacts.get(i));
            return new TreePathItem(artifacts.get(i), i == artifacts.size() - 1, vertex.isTransitive(),
                vertex.getDist());
          } else {
            return new TreePathItem(artifacts.get(i), i == artifacts.size() - 1, false, 1);
          }
        })
        .toList();
  }

  private Dependency getDependency(RenderContext context, Artifact parent, Artifact child) {
    return context.settings().reversed() ?
        context.graph().getEdge(child, parent) :
        context.graph().getEdge(parent, child);
  }

  private Set<Dependency> getChildArtifacts(RenderContext context) {
    if (context.settings().reversed()) {
      return context.graph().incomingEdgesOf(context.currentTreePathItem().artifact());
    } else {
      return context.graph().outgoingEdgesOf(context.currentTreePathItem().artifact());
    }
  }

  private Function<Dependency, Artifact> getChildArtifactFunction(RenderContext context) {
    return a -> context.settings().reversed() ?
        context.graph().getEdgeSource(a) :
        context.graph().getEdgeTarget(a);
  }

  private Predicate<Artifact> isRootPredicate(RenderContext context) {
    return a -> context.settings().reversed() ?
        context.graph().outDegreeOf(a) == 0 :
        context.graph().inDegreeOf(a) == 0;
  }

  private record TreePathItem(
      Artifact artifact,
      boolean isLast,
      boolean transitive,
      int dist
  ) {
  }

  private record RenderContext(
      PrintWriter writer,
      List<TreePathItem> treePath,
      TreePathItem currentTreePathItem,
      Graph<Artifact, Dependency> graph,
      Set<Artifact> visited,
      Settings settings) {

    RenderContext childContext(List<TreePathItem> childTreePath, TreePathItem childTreePathItem) {
      return new RenderContext(
          writer,
          childTreePath,
          childTreePathItem,
          graph,
          visited,
          settings
      );
    }
  }
}
