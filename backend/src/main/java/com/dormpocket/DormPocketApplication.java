package com.dormpocket;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
@OpenAPIDefinition(info = @Info(title = "寝口袋 API", version = "v1", description = "接口字段沿用 JSON 键名；每个字段同时标注中文名称及含义。"))
public class DormPocketApplication {
    public static void main(String[] args) {
        SpringApplication.run(DormPocketApplication.class, args);
    }
}
