package com.hkeducation.platform.job.parser;

import com.hkeducation.platform.common.enums.DataSourceEnum;
import com.hkeducation.platform.model.entity.SchoolEntity;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 公開數據解析器策略接口：每個數據來源一個實現，定時任務按來源選用。
 *
 * @author hk-education-platform team
 */
public interface DataParserStrategy {

    /**
     * 本解析器對應的數據來源。
     *
     * @return 數據來源枚舉
     */
    DataSourceEnum source();

    /**
     * 解析原始數據流為標準化學校 Entity 清單。
     *
     * <p>實現須跳過格式不合法的行，不得因單行錯誤令整批失敗；
     * 未知數值字段以 null 表示，禁止以 0 冒充未知。</p>
     *
     * @param inputStream 原始數據流
     * @return 標準化學校清單
     * @throws IOException 讀取失敗時拋出
     */
    List<SchoolEntity> parse(InputStream inputStream) throws IOException;
}
