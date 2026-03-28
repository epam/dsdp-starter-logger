/*
 * Copyright 2021 EPAM Systems.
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

import com.epam.digital.data.platform.starter.logger.aspect.LoggerAspect;
import com.epam.digital.data.platform.starter.logger.config.RequestLoggingFilterConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * @deprecated This class is deprecated.
 */
@Configuration
@Import(RequestLoggingFilterConfiguration.class)
@ComponentScan(basePackageClasses = LoggerAspect.class)
@ConditionalOnProperty(prefix = "platform.logging.aspect", name = "enabled", matchIfMissing = true)
@Deprecated
public class AspectBasedLoggingAutoConfiguration {

}
