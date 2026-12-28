/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.output.dot;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.Dependency;
import org.github.libi.dgraph.model.VertexSet;
import org.jgrapht.Graph;
import org.jgrapht.nio.Attribute;
import org.jgrapht.nio.AttributeType;
import org.jgrapht.nio.DefaultAttribute;
import org.jgrapht.nio.dot.DOTExporter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class GraphDotSerializationUtil {

  public static void dotExport(Graph<Artifact, Dependency> graph, File file,
                        Map<String, VertexSet> colorsToArtifacts) {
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
      ).findFirst().map(Map.Entry::getKey).ifPresent(color ->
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
}
