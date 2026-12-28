/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.gradle;

import org.approvej.ApprovalBuilder;
import org.approvej.approve.PathProviders;
import org.github.libi.dgraph.model.Project;
import org.junit.jupiter.api.Test;

import java.util.List;

class GradleCommandsUtilTest {

  @Test
  void shouldCreateCommandsForGivenProjects() {
    var rootProject = new Project("root", null);
    var projects = List.of(
        rootProject,
        new Project(":subproject1", rootProject),
        new Project(":subproject2", rootProject)
    );

    var commandList = GradleCommandsUtil.gradleCommandsForAllProjects(projects, "dependencies");
    ApprovalBuilder.approve(commandList).byFile(PathProviders.nextToTestInSubdirectory());
  }
}