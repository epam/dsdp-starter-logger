/*
 * Copyright 2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.starter.logger;

import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.config.plugins.PluginFactory;
import org.apache.logging.log4j.layout.template.json.resolver.EventResolver;
import org.apache.logging.log4j.layout.template.json.resolver.EventResolverContext;
import org.apache.logging.log4j.layout.template.json.resolver.EventResolverFactory;
import org.apache.logging.log4j.layout.template.json.resolver.PatternResolverFactory;
import org.apache.logging.log4j.layout.template.json.resolver.TemplateResolverConfig;
import org.apache.logging.log4j.layout.template.json.resolver.TemplateResolverFactory;
import org.apache.logging.log4j.layout.template.json.util.JsonWriter;

/**
 * Log4j2 JSON template resolver factory that creates a resolver for exception stack traces
 * rendered via a configurable {@code %ex{N}} pattern.
 *
 * <p>Unlike the built-in {@code pattern} resolver, this resolver reports itself as
 * non-resolvable (via {@link EventResolver#isResolvable(Object)}) when the log event carries
 * no thrown exception. This prevents the parent {@code exception} object in the JSON template
 * from being rendered at all for non-error log events.
 *
 * <p>Without this resolver the built-in {@code pattern} resolver always returns a string
 * (empty when there is no exception), which keeps the parent object in the output as
 * {@code "exception":{"stacktrace":""}}.
 *
 * <p>Template configuration:
 * <pre>
 * {
 *   "$resolver": "exceptionPattern",
 *   "pattern": "%ex{${sys:ddm.logging.stacktrace.max-entry-count:-full}}"
 * }
 * </pre>
 */
@Plugin(name = "ExceptionPatternResolverFactory", category = TemplateResolverFactory.CATEGORY)
public class ExceptionPatternResolverFactory implements EventResolverFactory {

  private static final ExceptionPatternResolverFactory INSTANCE = new ExceptionPatternResolverFactory();

  private ExceptionPatternResolverFactory() {}

  /** Returns the singleton instance used by the log4j2 plugin system. */
  @PluginFactory
  public static ExceptionPatternResolverFactory getInstance() {
    return INSTANCE;
  }

  /** Returns the resolver name {@code "exceptionPattern"} used in JSON template configurations. */
  @Override
  public String getName() {
    return "exceptionPattern";
  }

  /**
   * Creates a resolver that delegates rendering to a {@link PatternResolverFactory pattern resolver}
   * but overrides {@link EventResolver#isResolvable(Object)} to return {@code false} when the log
   * event has no thrown exception.
   */
  @Override
  public EventResolver create(EventResolverContext context, TemplateResolverConfig config) {
    var delegate = PatternResolverFactory.getInstance().create(context, config);
    return new Resolver(context.isStackTraceEnabled(), delegate);
  }

  /** Resolver instance produced by {@link ExceptionPatternResolverFactory}. */
  private record Resolver(boolean stackTraceEnabled, EventResolver delegate) implements EventResolver {

    @Override
    public boolean isResolvable() {
      return stackTraceEnabled;
    }

    /**
     * Returns {@code true} only when stack traces are enabled and the event carries a thrown
     * exception. A {@code false} return causes the enclosing {@code exception} JSON object to
     * be omitted entirely from the log output when there is no exception.
     */
    @Override
    public boolean isResolvable(LogEvent logEvent) {
      return stackTraceEnabled && logEvent.getThrown() != null;
    }

    @Override
    public void resolve(LogEvent logEvent, JsonWriter jsonWriter) {
      delegate.resolve(logEvent, jsonWriter);
    }
  }
}
