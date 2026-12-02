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

import java.util.regex.Pattern;
import org.apache.logging.log4j.message.Message;

/**
 * Log4j2 {@link Message} decorator that returns the formatted text with PII values masked.
 * <p>
 * Everything that reads the message text ({@link #getFormattedMessage()}, {@link #getFormat()}),
 * including appenders and the OpenTelemetry Java agent, sees the masked value. Message parameters
 * are not exposed because they may carry the original sensitive values. The {@link Throwable} is
 * delegated unchanged so Log4j2 still attaches the exception to the log event.
 */
final class MaskedMessage implements Message {

  private static final Object[] NO_PARAMETERS = new Object[0];

  private final Message delegate;
  private final Pattern pattern;
  private final String replacement;
  private String maskedMessage;

  MaskedMessage(Message delegate, Pattern pattern, String replacement) {
    this.delegate = delegate;
    this.pattern = pattern;
    this.replacement = replacement;
  }

  /**
   * Returns the formatted message with PII values replaced. The result is computed once.
   *
   * @return the masked message text
   */
  @Override
  public String getFormattedMessage() {
    if (maskedMessage == null) {
      maskedMessage = mask(delegate.getFormattedMessage());
    }
    return maskedMessage;
  }

  /**
   * Returns the message format with PII values replaced.
   *
   * @return the masked format, or {@code null} if the delegate has none
   */
  @Override
  public String getFormat() {
    return mask(delegate.getFormat());
  }

  /**
   * Returns an empty array so the original parameter values never leave the message.
   *
   * @return an empty array
   */
  @Override
  public Object[] getParameters() {
    return NO_PARAMETERS;
  }

  @Override
  public Throwable getThrowable() {
    return delegate.getThrowable();
  }

  @Override
  public String toString() {
    return getFormattedMessage();
  }

  private String mask(String text) {
    if (text == null) {
      return null;
    }
    return pattern.matcher(text).replaceAll(replacement);
  }
}
