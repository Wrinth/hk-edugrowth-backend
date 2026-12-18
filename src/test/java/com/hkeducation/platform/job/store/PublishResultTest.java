package com.hkeducation.platform.job.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.model.entity.TutoringEntity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 發布結果三態測試：首次發布、冪等跳過、空清單拒絕。
 *
 * @author hk-education-platform team
 */
class PublishResultTest {

    @Test
    void publishStates() {
        AppProperties properties = new AppProperties();
        properties.getDataSync().setTutoringFeedbackPath(
                System.getProperty("java.io.tmpdir") + "/tutoring-feedback-test.json");
        TutoringStore store = new TutoringStore(properties, new ObjectMapper());
        TutoringEntity entity = new TutoringEntity();
        entity.setId("tutoring-1");
        entity.setNameZh("測試教育中心");
        assertEquals(PublishResult.PUBLISHED, store.publish(List.of(entity)));
        assertEquals(PublishResult.UNCHANGED, store.publish(List.of(entity)));
        assertEquals(PublishResult.REJECTED, store.publish(List.of()));
        assertEquals("unchanged", PublishResult.UNCHANGED.label());
    }
}
