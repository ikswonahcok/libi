/*
 * Copyright (c) 2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.exception;

public class GradleCommandException extends RuntimeException {
  public GradleCommandException(String message) {
    super(message);
  }
}
