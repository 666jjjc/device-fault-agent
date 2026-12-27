package com.dms.faultagent.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AgentProperties.class)
@MapperScan("com.dms.faultagent.mapper")
public class AppConfig {
}
