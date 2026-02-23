package org.fabulous;

import org.fabulous.config.AppProperties;
import org.fabulous.flink.FlinkJobRunner;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(AppProperties.class)
public class TradingApp {
    public static void main(String[] args) {
        SpringApplication.run(TradingApp.class, args);
    }

    @Bean
    CommandLineRunner startFlinkJob(FlinkJobRunner runner) {
        return args -> runner.start();
    }
}
