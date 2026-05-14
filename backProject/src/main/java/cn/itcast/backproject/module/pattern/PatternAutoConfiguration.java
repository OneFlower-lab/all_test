package cn.itcast.backproject.module.pattern;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.pattern.enabled", havingValue = "true", matchIfMissing = false)
public class PatternAutoConfiguration {
}
