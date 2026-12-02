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

package com.epam.digital.data.platform.starter.logger.message;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Pattern;
import org.apache.logging.log4j.message.Message;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MaskingMessageFactoryTest {

  private final MaskingMessageFactory enabled = new MaskingMessageFactory(true,
      Pattern.compile(MaskingMessageFactory.DEFAULT_PATTERN),
      MaskingMessageFactory.DEFAULT_REPLACEMENT);
  private final MaskingMessageFactory disabled = new MaskingMessageFactory(false,
      Pattern.compile(MaskingMessageFactory.DEFAULT_PATTERN),
      MaskingMessageFactory.DEFAULT_REPLACEMENT);

  @Test
  @DisplayName("Should mask PII in a plain string message")
  void shouldMaskPlainMessage() {
    var message = enabled.newMessage("request params: pin=1111, password: qwerty, rnokpp = 9999999999");

    assertThat(message.getFormattedMessage())
        .isEqualTo("request params: pin=*** password: *** rnokpp = ***");
  }

  @Test
  @DisplayName("Should mask PII that is passed as a message parameter")
  void shouldMaskParameterizedMessage() {
    var message = enabled.newMessage("user data: password={} pin={}", "secret123", "4321");

    assertThat(message.getFormattedMessage()).isEqualTo("user data: password=*** pin=***");
  }

  @Test
  @DisplayName("Should mask PII in a message built from an object")
  void shouldMaskObjectMessage() {
    var message = enabled.newMessage((Object) "voen=1234567890");

    assertThat(message.getFormattedMessage()).isEqualTo("voen=***");
  }

  @Test
  @DisplayName("Should keep the throwable passed as the last parameter")
  void shouldKeepThrowable() {
    var cause = new IllegalStateException("boom");

    var message = enabled.newMessage("failed password={}", "secret123", cause);

    assertThat(message.getThrowable()).isSameAs(cause);
    assertThat(message.getFormattedMessage()).isEqualTo("failed password=***");
  }

  @Test
  @DisplayName("Should not expose the original parameters")
  void shouldNotExposeParameters() {
    var message = enabled.newMessage("password={}", "secret123");

    assertThat(message.getParameters()).isEmpty();
    assertThat(message.getFormat()).doesNotContain("secret123");
  }

  @Test
  @DisplayName("Should leave messages without PII unchanged")
  void shouldLeaveMessageWithoutPiiUnchanged() {
    var message = enabled.newMessage("user {} logged in", "john");

    assertThat(message.getFormattedMessage()).isEqualTo("user john logged in");
  }

  @Test
  @DisplayName("Should not mask when a key has no separator after it")
  void shouldNotMaskWithoutSeparator() {
    var message = enabled.newMessage("password is secret123");

    assertThat(message.getFormattedMessage()).isEqualTo("password is secret123");
  }

  @Test
  @DisplayName("Should return the original text when masking is disabled")
  void shouldNotMaskWhenDisabled() {
    Message message = disabled.newMessage("password={}", "secret123");

    assertThat(message.getFormattedMessage()).isEqualTo("password=secret123");
    assertThat(message.getParameters()).containsExactly("secret123");
  }

  @Test
  @DisplayName("Should support custom pattern and replacement")
  void shouldSupportCustomPatternAndReplacement() {
    var factory = new MaskingMessageFactory(true, Pattern.compile("(token=)\\S+"), "$1<hidden>");

    var message = factory.newMessage("token=abc123 password=secret");

    assertThat(message.getFormattedMessage()).isEqualTo("token=<hidden> password=secret");
  }
}
