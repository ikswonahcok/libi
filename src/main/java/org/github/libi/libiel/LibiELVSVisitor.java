/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.libiel;

import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.TerminalNode;
import org.github.libi.dgraph.model.VertexSet;
import org.github.libi.dgraph.operation.VertexSetOperations;
import org.github.libi.libiel.LibiELParser.*;
import org.github.libi.libiel.functions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class LibiELVSVisitor extends LibiELBaseVisitor<VertexSet> {

  private final LibiELVisitorCtx visitorCtx;

  @Override
  public VertexSet visitExpression(ExpressionContext ctx) {
    return super.visitVs(ctx.vs());
  }

  @Override
  public VertexSet visitVsFilter(VsFilterContext ctx) {
    var chCtxList = ctx.vsAll();
    if (chCtxList.isEmpty()) {
      return visitorCtx.getVertexSet();
    }
    if (chCtxList.size() == 1) {
      return visitVsAll(chCtxList.getFirst());
    }
    var fGraph = visitorCtx.getGraph();
    for (var chCtx : chCtxList) {
      var visitor = new LibiELVSVisitor(visitorCtx.createChild(fGraph));
      fGraph = fGraph.subgraph(new HashSet<>(visitor.visitVsAll(chCtx).getArtifacts()));
    }
    return new VertexSet(fGraph.vertexSet());
  }

  @Override
  public VertexSet visitVsSum(VsSumContext ctx) {
    var vertices = visitVsIntersect(ctx.vsIntersect(0));
    for (int i = 1; i <= (ctx.children.size() - 1) / 2; i++) {
      if (((TerminalNode) ctx.children.get(2 * i - 1)).getSymbol().getType() == LibiELParser.Plus) {
        vertices = VertexSetOperations.add(vertices,
            visitVsIntersect((VsIntersectContext) ctx.children.get(2 * i)));
      } else if (((TerminalNode) ctx.children.get(2 * i - 1)).getSymbol().getType()
          == LibiELParser.Minus) {
        vertices = VertexSetOperations.subtract(vertices,
            visitVsIntersect((VsIntersectContext) ctx.children.get(2 * i)));
      }
    }
    return vertices;
  }

  @Override
  public VertexSet visitVsIntersect(VsIntersectContext ctx) {
    var iter = ctx.vsUnaryFlow().iterator();
    var vertices = visitVsUnaryFlow(iter.next());
    while (iter.hasNext()) {
      vertices = VertexSetOperations.intersect(vertices, visitVsUnaryFlow(iter.next()));
    }
    return vertices;
  }

  @Override
  public VertexSet visitVsFlow(VsFlowContext ctx) {
    var vertices = visitVsNot(ctx.vsNot(0));
    for (SymbolContextPair<VsNotContext> pair : this.<VsNotContext>getSymbolContextPairs(ctx,
        1)) {
      var vertices2 = visitVsNot(pair.getSubtree());
      vertices = switch (pair.getSymbol()) {
        case LibiELParser.RArrow -> VertexSetOperations.intersect(
            VertexSetOperations.add(vertices, vertices2),
            VertexSetOperations.intersect(
                VertexSetOperations.directOut(visitorCtx.getGraph(), vertices),
                VertexSetOperations.directIn(visitorCtx.getGraph(), vertices2)));
        case LibiELParser.LArrow -> VertexSetOperations.intersect(
            VertexSetOperations.add(vertices, vertices2),
            VertexSetOperations.intersect(
                VertexSetOperations.directIn(visitorCtx.getGraph(), vertices),
                VertexSetOperations.directOut(visitorCtx.getGraph(), vertices2)));
        case LibiELParser.RLongArrow -> VertexSetOperations.intersect(
            VertexSetOperations.flowOut(visitorCtx.getGraph(), vertices),
            VertexSetOperations.flowIn(visitorCtx.getGraph(), vertices2));
        case LibiELParser.LLongArrow -> VertexSetOperations.intersect(
            VertexSetOperations.flowIn(visitorCtx.getGraph(), vertices),
            VertexSetOperations.flowOut(visitorCtx.getGraph(), vertices2));
        case LibiELParser.PipeRArrow -> VertexSetOperations.intersect(
            VertexSetOperations.add(vertices, vertices2),
            VertexSetOperations.intersect(
                VertexSetOperations.directOutSkipSource(visitorCtx.getGraph(), vertices),
                VertexSetOperations.directIn(visitorCtx.getGraph(), vertices2)));
        case LibiELParser.PipeLArrow -> VertexSetOperations.intersect(
            VertexSetOperations.add(vertices, vertices2),
            VertexSetOperations.intersect(
                VertexSetOperations.directInSkipSource(visitorCtx.getGraph(), vertices),
                VertexSetOperations.directOut(visitorCtx.getGraph(), vertices2)));
        case LibiELParser.PipeRLongArrow -> VertexSetOperations.intersect(
            VertexSetOperations.flowOutSkipSource(visitorCtx.getGraph(), vertices),
            VertexSetOperations.flowIn(visitorCtx.getGraph(), vertices2));
        case LibiELParser.PipeLLongArrow -> VertexSetOperations.intersect(
            VertexSetOperations.flowInSkipSource(visitorCtx.getGraph(), vertices),
            VertexSetOperations.flowOut(visitorCtx.getGraph(), vertices2));
        default -> vertices;
      };
    }
    return vertices;
  }

  @Override
  public VertexSet visitVsUnaryFlow(VsUnaryFlowContext ctx) {
    var vertices = visitVsFlow(ctx.vsFlow());
    for (var symbol : getSymbolList(ctx, 1)) {
      vertices = switch (symbol) {
        case LibiELParser.RArrow -> VertexSetOperations.directOut(visitorCtx.getGraph(), vertices);
        case LibiELParser.LArrow -> VertexSetOperations.directIn(visitorCtx.getGraph(), vertices);
        case LibiELParser.RLongArrow -> VertexSetOperations.flowOut(visitorCtx.getGraph(), vertices);
        case LibiELParser.LLongArrow -> VertexSetOperations.flowIn(visitorCtx.getGraph(), vertices);
        case LibiELParser.PipeRArrow -> VertexSetOperations.directOutSkipSource(visitorCtx.getGraph(), vertices);
        case LibiELParser.PipeLArrow -> VertexSetOperations.directInSkipSource(visitorCtx.getGraph(), vertices);
        case LibiELParser.PipeRLongArrow -> VertexSetOperations.flowOutSkipSource(visitorCtx.getGraph(), vertices);
        case LibiELParser.PipeLLongArrow -> VertexSetOperations.flowInSkipSource(visitorCtx.getGraph(), vertices);
        default -> vertices;
      };
    }
    return vertices;
  }

  @Override
  public VertexSet visitVsNot(VsNotContext ctx) {
    if (ctx.Not() == null) {
      return visitVsAtom(ctx.vsAtom());
    }
    return VertexSetOperations.subtract(visitorCtx.getVertexSet(), visitVsAtom(ctx.vsAtom()));
  }

  @Override
  public VertexSet visitVsSelector(VsSelectorContext ctx) {
    return super.visitVsSelector(ctx);
  }

  @Override
  public VertexSet visitVsId(VsIdContext ctx) {
    return VertexSetOperations.id(visitorCtx.getVertexSet(),
        ctx.string().getText().substring(1, ctx.string().getText().length() - 1));
  }

  @Override
  public VertexSet visitVsRe(VsReContext ctx) {
    return VertexSetOperations.re(visitorCtx.getVertexSet(),
        ctx.string().getText().substring(1, ctx.string().getText().length() - 1));
  }

  @Override
  public VertexSet visitVsGId(VsGIdContext ctx) {
    return VertexSetOperations.gid(visitorCtx.getVertexSet(),
        ctx.string().getText().substring(1, ctx.string().getText().length() - 1));
  }

  @Override
  public VertexSet visitVsGRe(VsGReContext ctx) {
    return VertexSetOperations.gre(visitorCtx.getVertexSet(),
        ctx.string().getText().substring(1, ctx.string().getText().length() - 1));
  }

  @Override
  public VertexSet visitVsAll(VsAllContext ctx) {
    if (ctx.All() == null) {
      return visitVsSum(ctx.vsSum());
    }
    var visitor = new LibiELVSVisitor(visitorCtx.createChildWithMainGraph());
    return visitor.visitVsSum(ctx.vsSum());
  }

  @Override
  public VertexSet visitVsCurrent(VsCurrentContext ctx) {
    return visitorCtx.getVertexSet();
  }

  @Override
  public VertexSet visitVsAtom(VsAtomContext ctx) {
    if (ctx.vs() != null) {
      return visitVs(ctx.vs());
    }
    if (ctx.vsFunction() != null) {
      return visitVsFunction(ctx.vsFunction());
    }
    if (ctx.vsSelector() != null) {
      return visitVsSelector(ctx.vsSelector());
    }
    return visitorCtx.getVertexSet();
  }

  @Override
  public VertexSet visitVsFunction(VsFunctionContext ctx) {
    String functionName = ctx.Word().getText();
    List<FunctionArgument> args = ctx.vsFunctionArgument().stream()
        .map(arg -> {
          if (arg.vs() != null) {
            return new FunctionArgumentVS(visitVs(arg.vs()));
          } else if (arg.string() != null) {
            return new FunctionArgumentString(
                arg.string().getText().substring(1, arg.string().getText().length() - 1));
          }
          return null;
        }).collect(Collectors.toList());
    List<ArgumentType> argTypes = args.stream()
        .map(FunctionArgument::getType)
        .collect(Collectors.toList());

    var func = visitorCtx.getEnv().getVsFunctions().get(
        VSFunctionSignature.builder()
            .name(functionName)
            .arguments(argTypes)
            .build());
    if (func == null) {
      throw new RuntimeException("No function " + functionName + " with arguments " + argTypes);
    }
    return func.call(visitorCtx, args);
  }

  private <C extends ParserRuleContext> List<SymbolContextPair<C>> getSymbolContextPairs(
      ParserRuleContext parent,
      int startIndex) {
    var result = new ArrayList<SymbolContextPair<C>>();
    for (int i = startIndex; i < parent.children.size() - 1; i += 2) {
      result.add(
          SymbolContextPair.<C>builder()
              .symbol(((TerminalNode) parent.children.get(i)).getSymbol().getType())
              .subtree((C) (parent.children.get(i + 1)))
              .build());
    }
    return result;
  }

  private List<Integer> getSymbolList(ParserRuleContext parent,
      int startIndex) {
    var result = new ArrayList<Integer>();
    for (int i = startIndex; i < parent.children.size(); i++) {
      result.add(((TerminalNode) parent.children.get(i)).getSymbol().getType());
    }
    return result;
  }

  @RequiredArgsConstructor
  @Getter
  @Builder
  private static class SymbolContextPair<C extends ParserRuleContext> {

    private final int symbol;

    private final C subtree;
  }
}
