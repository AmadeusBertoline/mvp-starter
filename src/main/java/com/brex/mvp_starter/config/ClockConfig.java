package com.brex.mvp_starter.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.brex.mvp_starter.service.BillingPeriod;

@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.system(BillingPeriod.ZONE);
    }
}
