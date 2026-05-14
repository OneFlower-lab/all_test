package cn.itcast.backproject.module.mysql;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.mysql.enabled", havingValue = "true", matchIfMissing = false)
public class MySqlAutoConfiguration {
}
