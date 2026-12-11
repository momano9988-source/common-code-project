package com.ccm.common.support;

import com.ccm.IntegrationTestSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** MockMvc 기반 통합 테스트 공통 부모(테스트용 컨트롤러 포함). */
@AutoConfigureMockMvc
@Import(CommonTestController.class)
public abstract class CommonWebTestSupport extends IntegrationTestSupport {

    @Autowired
    protected MockMvc mockMvc;
}
