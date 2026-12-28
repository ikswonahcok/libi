/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.output.json;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.Dependency;
import org.github.libi.dgraph.model.DependencyGraph;
import org.jgrapht.nio.Attribute;
import org.jgrapht.nio.DefaultAttribute;
import org.jgrapht.nio.json.JSONExporter;
import org.jgrapht.nio.json.JSONImporter;

import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.Writer;
import java.nio.file.Files;
import java.util.*;

@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class GraphJsonSerializationUtil {

  private static final String STRING_LIST_SEPARATOR = ",";
  private static final String ATTRIBUTE_TYPE = "type";
  private static final String ATTRIBUTE_IS_LIBRARY = "isLibrary";
  private static final String ATTRIBUTE_RUNTIME_DEPENDENCIES = "runtimeDependencies";
  private static final String ATTRIBUTE_COMPILE_DEPENDENCIES = "compileDependencies";

  private static final JSONExporter<Artifact, Dependency> JSON_EXPORTER = createJSONExporter();
  private static final JSONImporter<Artifact, Dependency> JSON_IMPORTER = createJSONImporter();

  public static void saveGraph(DependencyGraph dependencyGraph, File file) {
    try {
      Files.createDirectories(file.getParentFile().toPath());
      try (var writer = new FileWriter(file)) {
        serializeGraph(dependencyGraph, writer);
      }
    } catch (Exception e) {
      log.error("Couldn't save dependency graph to file {}", file.getName(), e);
      throw new RuntimeException(e);
    }
  }

  public static void serializeGraph(DependencyGraph dependencyGraph, Writer writer) {
    JSON_EXPORTER.exportGraph(dependencyGraph, writer);
  }

  public static DependencyGraph loadGraph(File file) {
    var graph = new DependencyGraph();
    JSON_IMPORTER.importGraph(graph, file);
    return graph;
  }

  public static DependencyGraph loadGraph(InputStream is) {
    var graph = new DependencyGraph();
    JSON_IMPORTER.importGraph(graph, is);
    return graph;
  }

  private static JSONExporter<Artifact, Dependency> createJSONExporter() {
    var exporter = new JSONExporter<Artifact, Dependency>(Artifact::getId);
    exporter.setVertexAttributeProvider((v) -> {
      Map<String, Attribute> map = new LinkedHashMap<>();
      map.put(ATTRIBUTE_IS_LIBRARY, DefaultAttribute.createAttribute(v.isLibrary()));
      map.put(ATTRIBUTE_RUNTIME_DEPENDENCIES, createSortedListAttribute(v.getRuntimeDependencies()));
      map.put(ATTRIBUTE_COMPILE_DEPENDENCIES, createSortedListAttribute(v.getCompileDependencies()));
      return map;
    });
    exporter.setEdgeAttributeProvider((e) -> {
      Map<String, Attribute> map = new LinkedHashMap<>();
      if (e.getType() != null) {
        map.put(ATTRIBUTE_TYPE, DefaultAttribute.createAttribute(e.getType().toString()));
      }
      return map;
    });
    return exporter;
  }

  private static JSONImporter<Artifact, Dependency> createJSONImporter() {
    var importer = new JSONImporter<Artifact, Dependency>();
    importer.setVertexFactory(Artifact::new);
    importer.setVertexWithAttributesFactory((id, attrs) -> {
      var v = new Artifact(id);
      getBooleanAttribute(attrs, ATTRIBUTE_IS_LIBRARY).ifPresent(v::setLibrary);
      getStringListAttribute(attrs, ATTRIBUTE_RUNTIME_DEPENDENCIES).ifPresent(v.getRuntimeDependencies()::addAll);
      getStringListAttribute(attrs, ATTRIBUTE_COMPILE_DEPENDENCIES).ifPresent(v.getCompileDependencies()::addAll);
      return v;
    });
    importer.setEdgeWithAttributesFactory(attrs -> {
      var dependency = new Dependency();
      getStringAttribute(attrs, ATTRIBUTE_TYPE)
          .flatMap(Dependency.Type::fromString)
          .ifPresent(dependency::setType);
      return dependency;
    });

    return importer;
  }

  private static Attribute createSortedListAttribute(Collection<String> list) {
    return DefaultAttribute.createAttribute(
        String.join(STRING_LIST_SEPARATOR, list.stream().sorted().toList()));
  }

  private static Optional<List<String>> getStringListAttribute(Map<String, Attribute> attrs, String name) {
    return getStringAttribute(attrs, name)
        .map(STRING_LIST_SEPARATOR::split)
        .map(Arrays::asList);
  }

  private static Optional<Boolean> getBooleanAttribute(Map<String, Attribute> attrs, String name) {
    return getStringAttribute(attrs, name)
        .map(v -> switch (v) {
          case "true" -> true;
          case "false" -> false;
          default -> null;
        });
  }

  private static Optional<String> getStringAttribute(Map<String, Attribute> attrs, String name) {
    return Optional.ofNullable(attrs.get(name))
        .map(Attribute::getValue);
  }
}
