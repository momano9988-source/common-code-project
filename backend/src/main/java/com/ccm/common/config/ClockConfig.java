package com.ccm.common.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 시간 기준 (TECH_STACK 8.1, ARCHITECTURE 6.1). 서비스는 이 {@link Clock}으로 트랜잭션당 한 번 시각을
 * 취득해 사용한다. 테스트에서는 이 빈을 대체해 시각을 고정한다.
 */
@Configuration
public class ClockConfig {

    public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    @Bean
    public Clock clock() {
        return Clock.system(ZONE);
    }
}
