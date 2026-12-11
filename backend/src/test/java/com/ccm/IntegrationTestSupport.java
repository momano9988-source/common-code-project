package com.ccm;

import java.util.UUID;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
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

    /**
     * 초기 admin 생성(TASK-006)은 계정 0건 기동 시 비밀번호 설정값이 없으면 기동을 중단한다. 통합 테스트는 실행 시 만든
     * 임의 값을 주입한다(값을 파일에 기재하지 않는다). 형식은 PasswordPolicy를 만족한다.
     */
    @DynamicPropertySource
    static void initialAdminPassword(DynamicPropertyRegistry registry) {
        String value = "a1" + UUID.randomUUID().toString().replace("-", "");
        registry.add("ccm.initial-admin.password", () -> value);
    }
}
