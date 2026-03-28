/*
 * Copyright 2025 EPAM Systems.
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

import com.epam.digital.data.platform.starter.logger.feign.DelegatingLogbookFeignClient;
import com.epam.digital.data.platform.starter.logger.logbook.InfoHttpLogWriter;
import com.epam.digital.data.platform.starter.logger.logbook.RequestBodyOnDebugStrategy;
import com.epam.digital.data.platform.starter.logger.logbook.WithoutBodyStrategyImpl;
import feign.Client;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.zalando.logbook.HttpLogFormatter;
import org.zalando.logbook.HttpLogWriter;
import org.zalando.logbook.Logbook;
import org.zalando.logbook.Strategy;
import org.zalando.logbook.core.DefaultHttpLogFormatter;

@Slf4j
@Configuration
public class LogbookInfoLoggingAutoConfiguration {

  @Bean
  @ConditionalOnProperty(prefix = "logbook.info-logging", name = "enabled")
  public HttpLogWriter httpLogWriter() {
    return new InfoHttpLogWriter();
  }

  @Bean
  @ConditionalOnProperty(prefix = "logbook", name = "strategy", havingValue = "request-body-on-debug")
  public Strategy strategy() {
    return new RequestBodyOnDebugStrategy();
  }

  @Bean
  @ConditionalOnProperty(prefix = "logbook", name = "strategy", havingValue = "without-body")
  public Strategy withoutBodyStrategy() {
    return new WithoutBodyStrategyImpl();
  }

  @Bean
  @ConditionalOnProperty(prefix = "logbook", name = "http-log-writer", havingValue = "default", matchIfMissing = true)
  public HttpLogFormatter httpLogFormatter() {
    return new DefaultHttpLogFormatter();
  }

  @Bean
  @ConditionalOnMissingBean(Client.class)
  @ConditionalOnProperty(prefix = "logbook.feign", name = "enabled")
  public Client client() {
    return new Client.Default(null, null);
  }

  @Bean
  @Primary
  @ConditionalOnProperty(prefix = "logbook.feign", name = "enabled")
  public DelegatingLogbookFeignClient delegatingLogbookFeignClient(Client originalClient, Logbook logbook) {
    return new DelegatingLogbookFeignClient(originalClient, logbook);
  }
}
