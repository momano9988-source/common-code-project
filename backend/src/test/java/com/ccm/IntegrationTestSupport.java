package com.ccm;

import java.util.UUID;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * 통합 테스트 공통 기반. 운영과 같은 PostgreSQL 컨테이너 하나를 JVM 전체에서 공유한다.
 * 컨테이너는 테스트 JVM이 끝나면 Testcontainers가 정리한다.
 */
@SpringBootTest
public abstract class IntegrationTestSupport {

    /** compose.yaml 과 같은 이미지 태그. */
    protected static final String POSTGRES_IMAGE = "postgres:18.7";

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer(POSTGRES_IMAGE).withPassword(UUID.randomUUID().toString());

    static {
        POSTGRES.start();
    }
}
