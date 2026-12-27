/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.exception.UncheckedInterruptedException;
import org.github.libi.exception.GradleCommandException;
import org.github.libi.services.extapp.ExtAppConfigProperties;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.List;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessService {

  private final ExtAppConfigProperties extAppConfigProperties;

  public Stream<String> runGradleCommands(List<String> commands, File dir) {
    try {
      var process = startProcess(Stream.concat(
              Stream.of(extAppConfigProperties.getGradlew(), "--no-scan"),
              commands.stream())
          .toList(), dir);
      var bis = new BufferedReader(new InputStreamReader(process.getInputStream()));

      return bis.lines().onClose(() -> {
        try {
          bis.close();
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        }
        try {
          var exitCode = process.waitFor();
          if (exitCode != 0) {
            log.error("Command {} executed in folder {} returned error code {}", commands, dir, exitCode);
            throw new GradleCommandException("Gradle command %s, executed in directory %s exited with error code %d"
                .formatted(String.join(" ", commands), dir.getPath(), exitCode));
          }
        } catch (InterruptedException e) {
          throw new UncheckedInterruptedException(e);
        }
      });
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  private Process startProcess(List<String> commands, File dir) throws IOException {
    return new ProcessBuilder(commands)
        .redirectErrorStream(true)
        .directory(dir)
        .start();
  }
}
