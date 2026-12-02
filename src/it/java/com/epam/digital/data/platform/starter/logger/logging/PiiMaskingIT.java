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

package com.epam.digital.data.platform.starter.logger.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import com.epam.digital.data.platform.starter.logger.message.MaskingMessageFactory;
import java.io.PrintStream;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Integration test that verifies PII field masking in log output. Tests that sensitive fields
 * (password, pin, voen, drfo, edrpou, rnokpp) are replaced with *** when logged.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = PiiMaskingIT.Config.class)
@ActiveProfiles("test")
class PiiMaskingIT {

  private static final Logger LOG4J_LOGGER = LogManager.getLogger(PiiMaskingIT.class,
      new MaskingMessageFactory(true,
          Pattern.compile("(?i)(password|passwd|pin|voen|drfo|edrpou|rnokpp)(\\s*[:=]\\s*)\\S+"),
          "$1$2***"));

  private final ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
  private final PrintStream originalOut = System.out;

  @BeforeEach
  void setUp() {
    System.setOut(new PrintStream(outputStream));
  }

  @AfterEach
  void tearDown() {
    System.setOut(originalOut);
  }

  @Test
  @DisplayName("Should mask password field in log output")
  void testPasswordMasking() {
    LOG4J_LOGGER.info("User authentication password=secret123");

    var output = outputStream.toString();
    assertThat(output)
        .contains("password=***")
        .doesNotContain("secret123");
  }

  @Test
  @DisplayName("Should mask passwd field in log output")
  void testPasswdMasking() {
    LOG4J_LOGGER.info("Database connection passwd=mypassword");

    var output = outputStream.toString();
    assertThat(output)
        .contains("passwd=***")
        .doesNotContain("mypassword");
  }

  @Test
  @DisplayName("Should mask pin field in log output")
  void testPinMasking() {
    LOG4J_LOGGER.info("User verification pin=12345");

    var output = outputStream.toString();
    assertThat(output)
        .contains("pin=***")
        .doesNotContain("12345");
  }

  @Test
  @DisplayName("Should mask voen field in log output")
  void testVoenMasking() {
    LOG4J_LOGGER.info("Tax identifier voen=1234567890");

    var output = outputStream.toString();
    assertThat(output)
        .contains("voen=***")
        .doesNotContain("1234567890");
  }

  @Test
  @DisplayName("Should mask drfo field in log output")
  void testDrfoMasking() {
    LOG4J_LOGGER.info("Individual tax code drfo=9876543210");

    var output = outputStream.toString();
    assertThat(output)
        .contains("drfo=***")
        .doesNotContain("9876543210");
  }

  @Test
  @DisplayName("Should mask edrpou field in log output")
  void testEdrpouMasking() {
    LOG4J_LOGGER.info("Legal entity code edrpou=12345678");

    var output = outputStream.toString();
    assertThat(output)
        .contains("edrpou=***")
        .doesNotContain("12345678");
  }

  @Test
  @DisplayName("Should mask rnokpp field in log output")
  void testRnokppMasking() {
    LOG4J_LOGGER.info("Tax number rnokpp=1234567890");

    var output = outputStream.toString();
    assertThat(output)
        .contains("rnokpp=***")
        .doesNotContain("1234567890");
  }

  @Test
  @DisplayName("Should mask fields with colon separator")
  void testColonSeparatorMasking() {
    LOG4J_LOGGER.info("User credentials password: secret123");

    var output = outputStream.toString();
    assertThat(output)
        .contains("password: ***")
        .doesNotContain("secret123");
  }

  @Test
  @DisplayName("Should mask fields with spaces around separator")
  void testSpacesAroundSeparatorMasking() {
    LOG4J_LOGGER.info("Credentials password = secret123");

    var output = outputStream.toString();
    assertThat(output)
        .contains("password = ***")
        .doesNotContain("secret123");
  }

  @Test
  @DisplayName("Should mask multiple PII fields in same message")
  void testMultiplePiiFieldsMasking() {
    LOG4J_LOGGER.info("User data: password=secret123, pin=12345, drfo=9876543210");

    var output = outputStream.toString();
    assertThat(output)
        .contains("password=***")
        .contains("pin=***")
        .contains("drfo=***")
        .doesNotContain("secret123")
        .doesNotContain("12345")
        .doesNotContain("9876543210");
  }

  @Test
  @DisplayName("Should be case-insensitive for PII field names")
  void testCaseInsensitiveMasking() {
    LOG4J_LOGGER.info("User credentials PASSWORD=secret123 PIN=12345");

    var output = outputStream.toString();
    assertThat(output)
        .contains("PASSWORD=***")
        .contains("PIN=***")
        .doesNotContain("secret123")
        .doesNotContain("12345");
  }

  @SpringBootConfiguration
  @EnableAutoConfiguration
  public static class Config {
  }
}
