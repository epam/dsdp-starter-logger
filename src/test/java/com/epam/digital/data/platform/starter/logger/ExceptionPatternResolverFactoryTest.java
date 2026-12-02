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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.NullConfiguration;
import org.apache.logging.log4j.layout.template.json.resolver.EventResolverContext;
import org.apache.logging.log4j.layout.template.json.resolver.TemplateResolverConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExceptionPatternResolverFactoryTest {

  private static final Configuration CONFIG = new NullConfiguration();

  private ExceptionPatternResolverFactory factory;

  @BeforeEach
  void setUp() {
    factory = ExceptionPatternResolverFactory.getInstance();
  }

  @Test
  void getName_returnsExceptionPattern() {
    assertThat(factory.getName()).isEqualTo("exceptionPattern");
  }

  @Test
  void isResolvable_withNoException_returnsFalse() {
    var resolver = createResolver("%ex{15}");
    var logEvent = mock(LogEvent.class);
    when(logEvent.getThrown()).thenReturn(null);

    assertThat(resolver.isResolvable(logEvent)).isFalse();
  }

  @Test
  void isResolvable_withException_returnsTrue() {
    var resolver = createResolver("%ex{15}");
    var logEvent = mock(LogEvent.class);
    when(logEvent.getThrown()).thenReturn(new RuntimeException("test"));

    assertThat(resolver.isResolvable(logEvent)).isTrue();
  }

  @Test
  void isResolvable_staticCheck_reflectsStackTraceEnabled() {
    var resolver = createResolver("%ex{15}");

    assertThat(resolver.isResolvable()).isTrue();
  }

  private org.apache.logging.log4j.layout.template.json.resolver.EventResolver createResolver(String pattern) {
    var context = mock(EventResolverContext.class);
    when(context.isStackTraceEnabled()).thenReturn(true);
    when(context.getConfiguration()).thenReturn(CONFIG);
    when(context.getCharset()).thenReturn(StandardCharsets.UTF_8);

    var config = mock(TemplateResolverConfig.class);
    when(config.getString("pattern")).thenReturn(pattern);

    return factory.create(context, config);
  }
}
