/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.libiel.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.github.libi.dgraph.model.DependencyGraph;
import org.github.libi.dgraph.model.VertexSet;
import org.github.libi.libiel.*;
import org.github.libi.libiel.functions.VSFunction;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class LibiELService {

  private final LibiELEnv libiELEnv;

  public LibiELService(LibiELEnv libiELEnv) {
    this.libiELEnv = libiELEnv;
  }

  public VertexSet filter(DependencyGraph dependencyGraph, String expression) {
    return filter(libiELEnv, dependencyGraph, dependencyGraph, expression);
  }

  public void addFunction(String name, String expr) {
    libiELEnv.getVsFunctions().addExpressionFunction(name, expr);
  }

  public static VertexSet filter(LibiELEnv env, DependencyGraph dependencyGraph,
                                 DependencyGraph mainGraph,
                                 String expression) {
    var charStream = CharStreams.fromString(expression);
    var lexer = new LibiELLexer(charStream);
    var tokens = new CommonTokenStream(lexer);
    var parser = new LibiELParser(tokens);
    var exp = parser.expression();
    return new LibiELVSVisitor(
        new LibiELVisitorCtx(env, dependencyGraph, mainGraph)).visitExpression(exp);
  }

  public List<VSFunction> getSortedFunctions() {
    return libiELEnv.getVsFunctions().getFunctions().stream()
        .sorted(VSFunction.comparator())
        .collect(Collectors.toList());
  }

  @PostConstruct
  public void loadFunctions() {
    Optional.of(new File("functions"))
        .filter(File::isFile)
        .ifPresent(this::readFunctions);
  }

  private void readFunctions(File file) {
    try (var br = new BufferedReader(new FileReader(file))) {
      br.lines()
          .map(l -> l.split("=", 2))
          .filter(t -> t.length == 2)
          .forEach(t -> addFunction(t[0], t[1]));
    } catch (IOException e) {
      log.error("Can't read functions from file", e);
    }
  }
}
