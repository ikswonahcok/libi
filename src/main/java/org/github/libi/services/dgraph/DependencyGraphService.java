/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;
import org.github.libi.cmdtree.GradleCommandTreeReader;
import org.github.libi.services.libiel.VerticeSet;
import org.jgrapht.Graph;
import org.jgrapht.nio.Attribute;
import org.jgrapht.nio.AttributeType;
import org.jgrapht.nio.DefaultAttribute;
import org.jgrapht.nio.dot.DOTExporter;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class DependencyGraphService {

  private final AtomicReference<DependencyGraph> workingGraph = new AtomicReference<>();
  private final GradlewService gradlewService;
  private final CommandOutputService commandOutputService;

  public DependencyGraph buildDependencyGraphUsingGradlew(Set<String> dirs) {
    var graph = new DependencyGraph();
    dirs.stream().map(File::new).forEach(file -> addDependencyRecursive(file, graph, 3));
    workingGraph.set(graph);
    return graph;
  }

  public List<Project> getProjects(File dir) {
    var listener = new ProjectsTreeLineListener();
    var treeReader = new GradleCommandTreeReader(listener);
    try (var lines = gradlewService.getGradlewProjectsOutput(dir)) {
      treeReader.readLines(lines);
    }
    listener.getProjects().forEach(project -> project.setDir(dir));
    return listener.getProjects();
  }

  public void scanDependencies(List<Project> projects, DependencyGraph graph,
                               Map<String, Artifact> project2Artifact) {
    var listener = new DGraphTreeLineListener(graph, commandOutputService);
    var treeReader = new GradleCommandTreeReader(listener);
    listener.setProjectName2ArtifactDict(project2Artifact);
    try (var output = gradlewService.getGradlewDependenciesOutput(projects)) {
      treeReader.readLines(output);
    }
  }

  public Map<String, Artifact> getArtifacts(List<Project> projects) {
    var properties = gradlewService.getProperties(projects);
    return properties.entrySet().stream()
        .map(e -> Pair.of(e.getKey(), new Artifact(e.getValue().get("group"), e.getValue().get("name"))))
        .collect(Collectors.toMap(Pair::getKey, Pair::getValue));
  }

  public void saveGraph(DependencyGraph dependencyGraph, File file) {
    try {
      Files.createDirectories(file.getParentFile().toPath());
      try (var writer = new FileWriter(file)) {
        GraphSerializationUtil.serializeGraph(dependencyGraph, writer);
      }
    } catch (Exception e) {
      log.error("Couldn't save dependency graph to file {}", file.getName(), e);
      throw new RuntimeException(e);
    }
  }

  public void loadGraph(File file) {
    this.workingGraph.set(GraphSerializationUtil.loadGraph(file));
  }

  public DependencyGraph getWorkingGraph() {
    return workingGraph.get();
  }

  public void dotExport(File file) {
    try {
      Files.createDirectories(file.getParentFile().toPath());
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
    dotExport(workingGraph.get().getGraph(), file);
  }

  public void dotExport(Graph<Artifact, Dependency> graph, File file) {
    dotExport(graph, file, Collections.emptyMap());
  }

  public void dotExport(Graph<Artifact, Dependency> graph, File file,
                        Map<String, VerticeSet> colorsToArtifacts) {
    try {
      Files.createDirectories(file.getParentFile().toPath());
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
    var exporter = new DOTExporter<Artifact, Dependency>();
    exporter.setVertexAttributeProvider(a -> {
      Map<String, Attribute> attrs = new HashMap<>();
      colorsToArtifacts.entrySet().stream().filter(e ->
          e.getValue().contains(a)
      ).findFirst().map(Entry::getKey).ifPresent(color ->
          {
            attrs.put("style", new DefaultAttribute<>("filled", AttributeType.STRING));
            attrs.put("fillcolor", new DefaultAttribute<>(color, AttributeType.STRING));
          }
      );
      attrs.put("label", new DefaultAttribute<>(a.getId(), AttributeType.STRING));
      return attrs;
    });
    exporter.setEdgeAttributeProvider(d -> {
      Map<String, Attribute> attrs = new HashMap<>();
      if (d.isTransitive()) {
        attrs.put("style", new DefaultAttribute<>("dashed", AttributeType.STRING));
        attrs.put("label", new DefaultAttribute<>(d.getDist(), AttributeType.INT));
      }
      return attrs;
    });
    exporter.setGraphAttributeProvider(() -> {
      Map<String, Attribute> attrs = new HashMap<>();
      attrs.put("rankdir", new DefaultAttribute<>("LR", AttributeType.STRING));
      return attrs;
    });
    exporter.exportGraph(graph, file);
  }

  private void addDependencyRecursive(File dir, DependencyGraph graph, int level) {
    if (level == 0 || !dir.exists() || !dir.isDirectory()) {
      return;
    }

    var gradlewFile = new File(dir, "gradlew");
    if (gradlewFile.exists()) {
      addDependency(dir, graph);
    } else {
      Stream.of(dir.listFiles()).sorted(Comparator.comparing(File::getName)).forEach(subDir -> {
        if (subDir.isDirectory()) {
          addDependencyRecursive(subDir, graph, level - 1);
        }
      });
    }
  }

  private void addDependency(File dir, DependencyGraph graph) {
    commandOutputService.printInfo("Processing gradle project in directory %s".formatted(dir.getPath()));
    var projects = getProjects(dir);
    var project2Artifact = new HashMap<>(getArtifacts(projects));
    scanDependencies(getProjects(dir), graph, project2Artifact);
  }
}
