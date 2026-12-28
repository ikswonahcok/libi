/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.libiel;

import org.approvej.approve.PathProviders;
import org.github.libi.cli.service.DependencyGraphService;
import org.github.libi.dgraph.model.Artifact;
import org.github.libi.dgraph.model.DependencyGraph;
import org.github.libi.libiel.service.LibiELService;
import org.github.libi.output.json.GraphJsonSerializationUtil;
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

  DependencyGraph workingGraph = GraphJsonSerializationUtil.loadGraph(
      LibiELServiceTest.class.getClassLoader().getResourceAsStream("graphs/spring-boot-4-1-1.json"));

  @Spy
  LibiELEnv libiELEnv = new LibiELEnv(List.of(new LibiELFunctions()));

  @InjectMocks
  LibiELService libiELService;


  @ParameterizedTest
  @CsvSource(delimiter = ';', quoteCharacter = '\"', value = {
      "byRegexp; re 'amqp'",
      "byId; id 'org.springframework.boot:spring-boot-activemq'",
      "byGroupId; gid 'org.springframework.boot'",
      "directDependencies; id 'org.springframework.boot:spring-boot-amqp' ->",
      "directDependenciesWithoutSource; id 'org.springframework.boot:spring-boot-amqp' |->",
      "directDependenciesToWithoutSource; id 'org.springframework.boot:spring-boot-amqp' |-> re 'spring-boot'",
      "dependenciesToWithoutSource; id 'org.springframework.boot:spring-boot-amqp' |--> re 'spring-boot'",
      "directDependentOn; id 'org.springframework.boot:spring-boot-amqp' <-",
      "directDependentOnWithoutSource; id 'org.springframework.boot:spring-boot-amqp' |<-",
      "dependentOnWithoutSource; id 'org.springframework.boot:spring-boot-amqp' |<--",
      "dependenciesFrom; id 'org.springframework.boot:spring-boot-amqp' <-- re 'starter-classic'",
      "dependenciesFromWithoutSource; id 'org.springframework.boot:spring-boot-amqp' |<-- re 'starter-classic'",
      "allRoots; roots",
      "leaves; re 'spring-boot-starter' filter leaves",
      "isolated; . - re 'spring' filter isolated",
      "difference; re 'spring' - re 'spring-boot'",
      "commonDependencies; (id 'org.springframework.data:spring-data-neo4j' -->) & (id 'org.springframework.data:spring-data-redis' -->)"
  })
  void shouldFilterDependencyGraphUsingExpression(String name, String expression) {
    var result = libiELService.filter(workingGraph, expression);

    approve(result.getArtifacts().stream().map(Artifact::getId).sorted().toList())
        .named(name)
        .byFile(PathProviders.nextToTestInSubdirectory());
  }

}