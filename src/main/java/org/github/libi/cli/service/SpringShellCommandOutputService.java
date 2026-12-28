/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.cli.service;

import lombok.extern.slf4j.Slf4j;
import org.github.libi.interfaces.CommandOutputService;
import org.springframework.shell.core.command.CommandContext;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SpringShellCommandOutputService implements CommandOutputService {

  private final ScopedValue<CommandContext> commandContext = ScopedValue.newInstance();

  @Override
  public void printInfo(String text) {
    log.info(text);
    print(text);
  }

  @Override
  public void printError(String text) {
    log.error(text);
    print("!ERROR!   " +text);
  }

  @Override
  public void printError(String text, Exception e) {
    log.error(text, e);
    print("!ERROR!   " +text);
    if (commandContext.isBound()) {
      e.printStackTrace(commandContext.get().outputWriter());
    }
  }

  public void runWithCommandContext(CommandContext commandContext, Runnable runnable) {
    ScopedValue.where(this.commandContext, commandContext).run(runnable);
  }

  private void print(String text) {
    if (commandContext.isBound()) {
      var writer = commandContext.get().outputWriter();
      writer.println(text);
      writer.flush();
    }
  }
}
