/*
 * Copyright (c) 2022-2026. Bartłomiej Kochanowski
 * Use of this file is governed by the BSD 3-clause license that
 * can be found in the LICENSE.txt file in the project root.
 */

package org.github.libi.libiel;

import lombok.Getter;
import org.github.libi.dgraph.model.VertexSet;
import org.github.libi.libiel.functions.*;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

@Getter
@Component
public class LibiELEnv {

  private final VSFunctions vsFunctions = new VSFunctions();

  public LibiELEnv(List<LibiELComponent> components) {
    components.forEach(this::addFunctions);
  }

  private void addFunctions(Object bean) {
    for (var method : bean.getClass().getMethods()) {
      var annotation = AnnotationUtils.findAnnotation(method, LibiELFunction.class);
      if (annotation != null) {
        var description = annotation.value();
        createVSFunctionSignature(method).ifPresent(signature ->
            vsFunctions.add(signature, (ctx, args) -> {
              Object[] functionArgs = new Object[args.size() + 1];
              functionArgs[0] = ctx;
              for (int i = 1; i < functionArgs.length; i++) {
                var arg = args.get(i - 1);
                if (arg instanceof FunctionArgumentString) {
                  functionArgs[i] = ((FunctionArgumentString) arg).getValue();
                } else if (arg instanceof FunctionArgumentVS) {
                  functionArgs[i] = ((FunctionArgumentVS) arg).getValue();
                }
              }
              try {
                return (VertexSet) method.invoke(bean, functionArgs);
              } catch (IllegalAccessException | InvocationTargetException e) {
                throw new RuntimeException(e);
              }
            }, description));
      }
    }
  }

  private Optional<VSFunctionSignature> createVSFunctionSignature(Method method) {
    if (method.getParameterCount() < 1) {
      return Optional.empty();
    }
    if (!VertexSet.class.isAssignableFrom(method.getReturnType())) {
      return Optional.empty();
    }
    var builder = VSFunctionSignature.builder();
    builder.name(method.getName());
    var parameters = method.getParameterTypes();
    if (!LibiELVisitorCtx.class.isAssignableFrom(parameters[0])) {
      return Optional.empty();
    }
    for (int i = 1; i < method.getParameterCount(); i++) {
      if (String.class.isAssignableFrom(parameters[i])) {
        builder.argument(ArgumentType.STRING);
      } else if (VertexSet.class.isAssignableFrom(parameters[i])) {
        builder.argument(ArgumentType.VS);
      } else {
        return Optional.empty();
      }
    }
    return Optional.of(builder.build());
  }
}
