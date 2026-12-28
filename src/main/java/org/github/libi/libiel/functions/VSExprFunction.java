/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.libiel.functions;

import lombok.RequiredArgsConstructor;
import org.github.libi.dgraph.model.VertexSet;
import org.github.libi.libiel.LibiELVisitorCtx;
import org.github.libi.libiel.service.LibiELService;

import java.util.List;

@RequiredArgsConstructor
public class VSExprFunction implements VSFunction.Function {

  private final String expr;

  @Override
  public VertexSet call(LibiELVisitorCtx ctx, List<FunctionArgument> args) {
    return LibiELService.filter(ctx.getEnv(), ctx.getGraph(), ctx.getMainGraph(), expr);
  }
}
