package cn.itcast.backproject.module.concurrency;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.concurrency.enabled", havingValue = "true", matchIfMissing = false)
public class ConcurrencyAutoConfiguration {
}
