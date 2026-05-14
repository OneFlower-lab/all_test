package cn.itcast.backproject.backproject;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(excludeName = {
    "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration",
    "org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration",
    "org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration",
    "org.redisson.spring.starter.RedissonAutoConfigurationV2"
})
public class BackProjectApplication {

	public static void main(String[] args) {
		SpringApplication.run(BackProjectApplication.class, args);
	}

}
