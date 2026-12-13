/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.services.dgraph;

public interface CommandOutputService {

  void printInfo(String text);
  void printError(String text);
  void printError(String text, Exception e);

}
