/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.libiel;

import org.approvej.approve.PathProviders;
import org.github.libi.services.dgraph.Artifact;
import org.github.libi.services.dgraph.DependencyGraph;
import org.github.libi.services.dgraph.DependencyGraphService;
import org.github.libi.services.dgraph.GraphSerializationUtil;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.approvej.ApprovalBuilder.approve;

@ExtendWith(MockitoExtension.class)
class LibiELServiceTest {

  @Mock
  DependencyGraphService dependencyGraphService;

  DependencyGraph workingGraph = GraphSerializationUtil.loadGraph(
      LibiELServiceTest.class.getClassLoader().getResourceAsStream("graphs/spring-boot-4-1-1.json"));

  @Spy
  LibiELEnv libiELEnv = new LibiELEnv(List.of(new LibiELFunctions()));

  @InjectMocks
  LibiELService libiELService;

  @ParameterizedTest
  @CsvSource(delimiter = ';', quoteCharacter = '\"', value = {
      "allSpringBoot; re 'spring-boot'",
      "activemqById; id 'org.springframework.boot:spring-boot-activemq'",
      "amqpDirectDependencies; id 'org.springframework.boot:spring-boot-amqp' ->",
      "dependentOn; id 'org.springframework.boot:spring-boot-amqp' <-",
      "allRoots; roots",
      "springBootGraphLeaves; re 'spring-boot-starter' filter leaves",
      "isolatedAfterRemovingSpring; . - re 'spring' filter isolated",
      "springNonSpringBoot; re 'spring' - re 'spring-boot'",
      "commonDependenciesOfNeo4jAndRedis; (id 'org.springframework.data:spring-data-neo4j' -->) & (id 'org.springframework.data:spring-data-redis' -->)"
  })
  void shouldFilterDependencyGraphUsingExpression(String name, String expression) {
    var result = libiELService.filter(workingGraph, expression);

    approve(result.getArtifacts().stream().map(Artifact::getId).sorted().toList())
        .named(name)
        .byFile(PathProviders.nextToTestInSubdirectory());
  }


}