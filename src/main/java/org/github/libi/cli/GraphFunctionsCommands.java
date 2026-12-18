/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.cli;

import lombok.RequiredArgsConstructor;
import org.github.libi.services.libiel.LibiELService;
import org.springframework.shell.core.command.CommandContext;
import org.springframework.shell.core.command.annotation.Argument;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GraphFunctionsCommands {

  private final LibiELService libiELService;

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
}
