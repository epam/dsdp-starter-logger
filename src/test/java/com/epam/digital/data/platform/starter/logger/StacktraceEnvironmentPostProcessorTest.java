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

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class StacktraceEnvironmentPostProcessorTest {

  private final StacktraceEnvironmentPostProcessor processor =
      new StacktraceEnvironmentPostProcessor();

  @AfterEach
  void clearSystemProperty() {
    System.clearProperty(StacktraceEnvironmentPostProcessor.SYSTEM_PROPERTY);
  }

  @Test
  void whenPropertyIsSet_thenSystemPropertyIsPopulated() {
    var env = new MockEnvironment();
    env.setProperty(StacktraceEnvironmentPostProcessor.PROPERTY_NAME, "20");

    processor.postProcessEnvironment(env, null);

    assertThat(System.getProperty(StacktraceEnvironmentPostProcessor.SYSTEM_PROPERTY))
        .isEqualTo("20");
  }

  @Test
  void whenPropertyIsAbsent_thenSystemPropertyIsNotSet() {
    processor.postProcessEnvironment(new MockEnvironment(), null);

    assertThat(System.getProperty(StacktraceEnvironmentPostProcessor.SYSTEM_PROPERTY)).isNull();
  }
}
