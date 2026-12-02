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


package com.epam.digital.data.platform.starter.logger.annotation;

import com.epam.digital.data.platform.starter.logger.LogbookInfoLoggingAutoConfiguration;
import com.epam.digital.data.platform.starter.logger.feign.DelegatingLogbookFeignClient;
import feign.Client;
import feign.hc5.ApacheHttp5Client;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = {FeignLogbookIT.Config.class, LogbookInfoLoggingAutoConfiguration.class})
@ActiveProfiles("test")
class FeignLogbookIT {

  @Autowired
  Client client;

  @Test
  @DisplayName("Should configure Feign client as DelegatingLogbookFeignClient with OkHttpClient delegate")
  void testClientIsNeededType() {
    // Check that a client is not null
    assertNotNull(client, "Feign client should be configured and injected");

    // Verify the client is of a correct wrapper type
    assertInstanceOf(DelegatingLogbookFeignClient.class, client,
        "Expected client to be DelegatingLogbookFeignClient but was: " + client.getClass().getSimpleName());

    // Verify the delegate is of a correct underlying type
    var delegate = ((DelegatingLogbookFeignClient) client).getDelegate();
    assertInstanceOf(ApacheHttp5Client.class, delegate,
        "Expected delegate to be ApacheHttp5Client but was: " + delegate.getClass().getSimpleName());
  }

  @SpringBootConfiguration
  @EnableAutoConfiguration
  public static class Config {

    @Bean
    public Client feignClient() {
      return Mockito.mock(ApacheHttp5Client.class);
    }
  }
}
