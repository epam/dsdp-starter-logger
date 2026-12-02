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

import java.util.Objects;
import java.util.regex.Pattern;
import org.apache.logging.log4j.message.AbstractMessageFactory;
import org.apache.logging.log4j.message.Message;
import org.apache.logging.log4j.message.ObjectMessage;
import org.apache.logging.log4j.message.ParameterizedMessageFactory;
import org.apache.logging.log4j.message.SimpleMessage;

/**
 * Log4j2 message factory that builds log messages with PII (Personally Identifiable Information)
 * values already masked, so every consumer of the log event receives the masked text. This
 * includes the OpenTelemetry Java agent, which reads the event before any appender runs.
 * <p>
 * Registered through {@code log4j2.messageFactory} in {@code log4j2.component.properties}.
 * <p>
 * <b>Disabled by default.</b> When disabled, messages are created by
 * {@link ParameterizedMessageFactory}, the Log4j2 default for web applications.
 * <p>
 * Environment variables:
 * <ul>
 *   <li>{@code LOG_MASKING_MESSAGE} - {@code true} enables masking</li>
 *   <li>{@code LOG_PII_MASK_PATTERN} - regex of the values to mask</li>
 *   <li>{@code LOG_PII_MASK_REPLACEMENT} - replacement string</li>
 * </ul>
 */
public class MaskingMessageFactory extends AbstractMessageFactory {

  static final String ENABLED_ENV = "LOG_MASKING_MESSAGE";
  static final String PATTERN_ENV = "LOG_PII_MASK_PATTERN";
  static final String REPLACEMENT_ENV = "LOG_PII_MASK_REPLACEMENT";

  static final String DEFAULT_PATTERN =
      "(?i)(password|passwd|pin|voen|drfo|edrpou|rnokpp)(\\s*[:=]\\s*)\\S+";
  static final String DEFAULT_REPLACEMENT = "$1$2***";

  private static final long serialVersionUID = 1L;

  private final boolean enabled;
  private final Pattern pattern;
  private final String replacement;

  /**
   * Creates the factory from environment variables. Required by Log4j2, which instantiates the
   * class named in {@code log4j2.messageFactory} through its public no-argument constructor.
   */
  public MaskingMessageFactory() {
    this(Boolean.parseBoolean(System.getenv(ENABLED_ENV)),
        Pattern.compile(Objects.requireNonNullElse(System.getenv(PATTERN_ENV), DEFAULT_PATTERN)),
        Objects.requireNonNullElse(System.getenv(REPLACEMENT_ENV), DEFAULT_REPLACEMENT));
  }

  /**
   * Creates the factory with explicit settings.
   *
   * @param enabled whether PII masking is applied
   * @param pattern the regular expression matching PII fields
   * @param replacement the replacement string (supports capture group references like $1, $2)
   */
  public MaskingMessageFactory(boolean enabled, Pattern pattern, String replacement) {
    this.enabled = enabled;
    this.pattern = pattern;
    this.replacement = replacement;
  }

  @Override
  public Message newMessage(CharSequence message) {
    return mask(new SimpleMessage(message));
  }

  @Override
  public Message newMessage(Object message) {
    return mask(new ObjectMessage(message));
  }

  @Override
  public Message newMessage(String message) {
    return mask(new SimpleMessage(message));
  }

  @Override
  public Message newMessage(String message, Object... params) {
    return mask(ParameterizedMessageFactory.INSTANCE.newMessage(message, params));
  }

  private Message mask(Message message) {
    return enabled ? new MaskedMessage(message, pattern, replacement) : message;
  }
}
