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
import feign.Client;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.zalando.logbook.Logbook;

/**
 * Autoconfiguration for Logbook integration with Feign clients.
 *
 * <p>Only activated when {@code feign.Client} is present on the classpath, making
 * {@code feign-core} an optional dependency for consumers that do not use Feign.
 *
 * <p>Wraps the registered {@link Client} bean with {@link DelegatingLogbookFeignClient}
 * to route all Feign calls through Logbook for HTTP logging.
 */
@Configuration
@ConditionalOnClass(Client.class)
@ConditionalOnProperty(prefix = "logbook.feign", name = "enabled")
public class LogbookFeignAutoConfiguration {

  /**
   * Registers a default {@link Client} if none is provided by the consumer.
   *
   * @return a plain {@link Client.Default} with no SSL customization
   */
  @Bean
  @ConditionalOnMissingBean(Client.class)
  public Client client() {
    return new Client.Default(null, null);
  }

  /**
   * Wraps the existing {@link Client} bean with {@link DelegatingLogbookFeignClient}
   * to enable Logbook HTTP logging for all Feign requests.
   *
   * @param originalClient the Feign client to delegate to
   * @param logbook the Logbook instance used for logging
   * @return a {@link DelegatingLogbookFeignClient} wrapping the original client
   */
  @Bean
  @Primary
  public DelegatingLogbookFeignClient delegatingLogbookFeignClient(Client originalClient,
      Logbook logbook) {
    return new DelegatingLogbookFeignClient(originalClient, logbook);
  }
}
