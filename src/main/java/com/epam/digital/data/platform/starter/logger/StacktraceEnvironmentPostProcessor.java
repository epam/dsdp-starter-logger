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

import org.springframework.boot.SpringApplication;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * Propagates {@code platform.logging.stacktrace.max-entry-count} from the Spring environment to
 * the JVM system property {@code ddm.logging.stacktrace.max-entry-count} so that Log4j2's JSON
 * template layout can use it during logging system initialization, which occurs before the Spring
 * application context is fully started.
 *
 * <p>When the property is absent, no system property is set and the JSON template falls back to
 * its default of {@code full} (unlimited frames).
 *
 * <p>Usage in {@code application.yml}:
 * <pre>
 * platform:
 *   logging:
 *     stacktrace:
 *       max-entry-count: 15
 * </pre>
 */
public class StacktraceEnvironmentPostProcessor implements EnvironmentPostProcessor {

  /** Spring application property name. */
  static final String PROPERTY_NAME = "platform.logging.stacktrace.max-entry-count";

  /** JVM system property read by the Log4j2 JSON layout template. */
  static final String SYSTEM_PROPERTY = "ddm.logging.stacktrace.max-entry-count";

  @Override
  public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
    var value = environment.getProperty(PROPERTY_NAME);
    if (value != null) {
      System.setProperty(SYSTEM_PROPERTY, value);
    }
  }
}
