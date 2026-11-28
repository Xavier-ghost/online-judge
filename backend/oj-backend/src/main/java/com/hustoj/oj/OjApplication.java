package com.hustoj.oj;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableCaching
@EnableScheduling
@EnableMethodSecurity
@SpringBootApplication
@MapperScan("com.hustoj.oj.**.mapper")
public class OjApplication {
  public static void main(String[] args) {
    SpringApplication.run(OjApplication.class, args);
  }
}

