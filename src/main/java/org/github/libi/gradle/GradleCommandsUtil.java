/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.gradle;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.github.libi.dgraph.model.Project;

import java.util.List;
import java.util.function.Function;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class GradleCommandsUtil {

  public static List<String> gradleCommandsForAllProjects(List<Project> projects, String command) {
    return projects.stream()
        .map(toProjectCommand(command))
        .toList();
  }

  private static Function<Project, String> toProjectCommand(String command) {
    return p -> p.isRoot() ? command : p.getName() + ":" + command;
  }
}
