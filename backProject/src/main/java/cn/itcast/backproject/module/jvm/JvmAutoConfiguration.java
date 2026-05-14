package cn.itcast.backproject.module.jvm;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.jvm.enabled", havingValue = "true", matchIfMissing = false)
public class JvmAutoConfiguration {
}
