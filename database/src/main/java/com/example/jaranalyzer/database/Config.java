package com.example.jaranalyzer.database;

import com.baomidou.mybatisplus.core.injector.ISqlInjector;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.object.SqlCall;

@Configuration
public class Config {

    @Bean
    public ISqlInjector sqlInjector() {
        return new CustomSqlInjector();
    }

}
