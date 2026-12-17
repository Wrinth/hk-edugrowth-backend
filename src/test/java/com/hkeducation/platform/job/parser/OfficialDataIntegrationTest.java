package com.hkeducation.platform.job.parser;

import com.hkeducation.platform.job.SchoolDataMergeService;
import com.hkeducation.platform.model.entity.SchoolEntity;
import org.junit.jupiter.api.Test;

import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 官方數據全量整合測試：以環境變數 OFFICIAL_DATA_DIR 指向已下載的
 * 官方 CSV 目錄時才執行，驗證主數據與概覽合併覆蓋率。
 *
 * @author hk-education-platform team
 */
class OfficialDataIntegrationTest {

    @Test
    void mergesOfficialDatasetsWithHighCoverage() throws Exception {
        String dir = System.getenv("OFFICIAL_DATA_DIR");
        assumeTrue(dir != null && Files.isDirectory(Path.of(dir)),
                "OFFICIAL_DATA_DIR not set, skip official data integration test");
        List<SchoolEntity> schools;
        try (InputStream input = new FileInputStream(Path.of(dir, "SCH_LOC_EDB.csv").toFile())) {
            schools = new EdbSchoolLocationParser().parse(input);
        }
        assertTrue(schools.size() > 3000, "expected >3000 schools, got " + schools.size());

        SchoolDataMergeService mergeService = new SchoolDataMergeService();
        try (InputStream input = new FileInputStream(Path.of(dir, "KGP_2026_tc.csv").toFile())) {
            mergeService.mergeEnrichment(schools, new KindergartenProfileParser().parse(input));
        }
        try (InputStream input = new FileInputStream(Path.of(dir, "psp_2025_tc.csv").toFile())) {
            mergeService.mergeEnrichment(schools, new PrimaryProfileParser().parse(input));
        }
        try (InputStream input = new FileInputStream(
                Path.of(dir, "ssp_2025_2026_tc.csv").toFile())) {
            mergeService.mergeEnrichment(schools, new SecondaryProfileParser().parse(input));
        }

        long kindergartenSchemeKnown = schools.stream()
                .filter(s -> "kindergarten".equals(s.getLevel()))
                .filter(s -> s.getJoinsKindergartenEducationScheme() != null)
                .count();
        long primaryNetKnown = schools.stream()
                .filter(s -> "primary".equals(s.getLevel()))
                .filter(s -> s.getSchoolNet() != null)
                .count();
        System.out.printf("official data: total=%d kgSchemeKnown=%d primaryNetKnown=%d%n",
                schools.size(), kindergartenSchemeKnown, primaryNetKnown);
        assertTrue(kindergartenSchemeKnown > 800);
        assertTrue(primaryNetKnown > 400);
    }
}
