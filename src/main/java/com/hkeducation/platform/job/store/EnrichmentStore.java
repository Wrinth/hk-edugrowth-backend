package com.hkeducation.platform.job.store;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkeducation.platform.common.config.AppProperties;
import com.hkeducation.platform.model.dto.SchoolEnrichmentDTO;
import com.hkeducation.platform.model.dto.TutoringEnrichmentDTO;
import com.hkeducation.platform.model.vo.SchoolEnrichmentVO;
import com.hkeducation.platform.model.vo.TutoringEnrichmentVO;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 深度補充數據雙層儲存：獨立 JSON 檔，與教育局基礎數據分離，
 * 定時同步永不覆蓋；讀取時在記憶體合併。寫入冪等（null 不覆蓋）。
 *
 * @author hk-education-platform team
 */
@Component
public class EnrichmentStore {

    /** 日誌。 */
    private static final Logger LOGGER = LoggerFactory.getLogger(EnrichmentStore.class);

    /** 學校補充數據（schoolId 到補充欄位）。 */
    private final Map<String, SchoolEnrichmentVO> schools = new ConcurrentHashMap<>();

    /** 補習社補充數據（tutoringId 到補充欄位）。 */
    private final Map<String, TutoringEnrichmentVO> tutoring = new ConcurrentHashMap<>();

    /** JSON 處理器。 */
    private final ObjectMapper objectMapper;

    /** 應用配置。 */
    private final AppProperties properties;

    /**
     * 建立儲存。
     *
     * @param objectMapper JSON 處理器
     * @param properties   應用配置
     */
    public EnrichmentStore(ObjectMapper objectMapper, AppProperties properties) {
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    /** 啟動時先載入倉庫種子備份，再以運行期檔案覆蓋（防容器重置遺失）。 */
    @PostConstruct
    public void load() {
        loadSeed("enrichment/school-enrichment.json",
                new TypeReference<Map<String, SchoolEnrichmentVO>>() { }, schools);
        loadSeed("enrichment/tutoring-enrichment.json",
                new TypeReference<Map<String, TutoringEnrichmentVO>>() { }, tutoring);
        loadFile(Path.of(properties.getDataSync().getSchoolEnrichmentPath()),
                new TypeReference<Map<String, SchoolEnrichmentVO>>() { }, schools);
        loadFile(Path.of(properties.getDataSync().getTutoringEnrichmentPath()),
                new TypeReference<Map<String, TutoringEnrichmentVO>>() { }, tutoring);
        LOGGER.info("Enrichment loaded, schools={}, tutoring={}", schools.size(), tutoring.size());
    }

    /**
     * 取得學校補充數據。
     *
     * @param schoolId 學校編號
     * @return 補充數據，無則 null
     */
    public SchoolEnrichmentVO schoolEnrichment(String schoolId) {
        return schools.get(schoolId);
    }

    /**
     * 取得補習社補充數據。
     *
     * @param tutoringId 補習社編號
     * @return 補充數據，無則 null
     */
    public TutoringEnrichmentVO tutoringEnrichment(String tutoringId) {
        return tutoring.get(tutoringId);
    }

    /**
     * 合併官方底層資料與深度種子：種子非空欄位覆蓋官方值，
     * 官方值填補種子缺口；任一為 null 時回另一方。
     *
     * @param official 官方概覽批量欄位（底層）
     * @param deep     人工挖掘深度種子（覆蓋層）
     * @return 有效補充數據，兩者皆空回 null
     */
    public static SchoolEnrichmentVO mergeProfiles(SchoolEnrichmentVO official,
                                                   SchoolEnrichmentVO deep) {
        if (official == null) {
            return deep;
        }
        if (deep == null) {
            return official;
        }
        try {
            java.lang.reflect.RecordComponent[] components =
                    SchoolEnrichmentVO.class.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] args = new Object[components.length];
            java.util.Set<String> officialGeneric = official.genericFields() == null
                    ? java.util.Set.of() : new java.util.HashSet<>(official.genericFields());
            java.util.Set<String> deepGeneric = deep.genericFields() == null
                    ? java.util.Set.of() : new java.util.HashSet<>(deep.genericFields());
            java.util.List<String> mergedGeneric = new java.util.ArrayList<>();
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                String name = components[i].getName();
                Object deepValue = components[i].getAccessor().invoke(deep);
                boolean empty = deepValue == null
                        || (deepValue instanceof java.util.Collection<?> collection
                        && collection.isEmpty());
                args[i] = empty ? components[i].getAccessor().invoke(official) : deepValue;
                // 通用標記跟顯示值走：種子校本值覆蓋即除標，種子本身標通用則保留
                if (!"genericFields".equals(name) && args[i] != null
                        && (empty ? officialGeneric.contains(name) : deepGeneric.contains(name))) {
                    mergedGeneric.add(name);
                }
            }
            for (int i = 0; i < components.length; i++) {
                if ("genericFields".equals(components[i].getName())) {
                    args[i] = mergedGeneric.isEmpty() ? null : mergedGeneric;
                }
            }
            return SchoolEnrichmentVO.class.getDeclaredConstructor(types).newInstance(args);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("profile merge failed", exception);
        }
    }

    /**
     * 批量冪等合併學校補充數據並持久化。
     *
     * @param items 更新項清單
     * @return 處理項數
     */
    public synchronized int mergeSchools(List<SchoolEnrichmentDTO> items) {
        for (SchoolEnrichmentDTO item : items) {
            SchoolEnrichmentVO old = schools.get(item.schoolId());
            schools.put(item.schoolId(), new SchoolEnrichmentVO(
                    pick(item.officialWebsite(), old == null ? null : old.officialWebsite()),
                    pick(item.socialLinks(), old == null ? null : old.socialLinks()),
                    pick(item.annualTuitionFee(), old == null ? null : old.annualTuitionFee()),
                    pick(item.teachingLanguage(), old == null ? null : old.teachingLanguage()),
                    pick(item.teacherQualificationSummary(), old == null ? null : old.teacherQualificationSummary()),
                    pick(item.feederSchoolsOrAchievements(), old == null ? null : old.feederSchoolsOrAchievements()),
                    pick(item.parentReviewSummary(), old == null ? null : old.parentReviewSummary()),
                    pick(item.parentReviewTags(), old == null ? null : old.parentReviewTags()),
                    pick(item.minedAt(), old == null ? null : old.minedAt()),
                    pick(item.status(), old == null ? null : old.status()),
                    pick(item.motto(), old == null ? null : old.motto()),
                    pick(item.mission(), old == null ? null : old.mission()),
                    pick(item.sponsoringBody(), old == null ? null : old.sponsoringBody()),
                    pick(item.foundedYear(), old == null ? null : old.foundedYear()),
                    pick(item.phone(), old == null ? null : old.phone()),
                    pick(item.email(), old == null ? null : old.email()),
                    pick(item.principalName(), old == null ? null : old.principalName()),
                    pick(item.teacherCount(), old == null ? null : old.teacherCount()),
                    pick(item.classStructure(), old == null ? null : old.classStructure()),
                    pick(item.studentCount(), old == null ? null : old.studentCount()),
                    pick(item.mediumOfInstruction(), old == null ? null : old.mediumOfInstruction()),
                    pick(item.languagePolicy(), old == null ? null : old.languagePolicy()),
                    pick(item.bandReference(), old == null ? null : old.bandReference()),
                    pick(item.admissionInfo(), old == null ? null : old.admissionInfo()),
                    pick(item.facilities(), old == null ? null : old.facilities()),
                    pick(item.extracurricularActivities(), old == null ? null : old.extracurricularActivities()),
                    pick(item.schoolBusInfo(), old == null ? null : old.schoolBusInfo()),
                    pick(item.lunchInfo(), old == null ? null : old.lunchInfo()),
                    pick(item.throughTrainInfo(), old == null ? null : old.throughTrainInfo()),
                    pick(item.classCounts(), old == null ? null : old.classCounts()),
                    pick(item.classCountsYear(), old == null ? null : old.classCountsYear()),
                    pick(item.teacherCountNum(), old == null ? null : old.teacherCountNum()),
                    pick(item.teacherQualificationStats(), old == null ? null : old.teacherQualificationStats()),
                    pick(item.teacherExperienceStats(), old == null ? null : old.teacherExperienceStats()),
                    pick(item.fax(), old == null ? null : old.fax()),
                    pick(item.supervisorName(), old == null ? null : old.supervisorName()),
                    pick(item.admissionDeadline(), old == null ? null : old.admissionDeadline()),
                    pick(item.admissionQuota(), old == null ? null : old.admissionQuota()),
                    pick(item.admissionRequirements(), old == null ? null : old.admissionRequirements()),
                    pick(item.tuitionYear(), old == null ? null : old.tuitionYear()),
                    pick(item.openDayDate(), old == null ? null : old.openDayDate()),
                    pick(item.preNurseryInfo(), old == null ? null : old.preNurseryInfo()),
                    pick(item.preNurseryAge(), old == null ? null : old.preNurseryAge()),
                    pick(item.preNurseryTuitionHalfDay(), old == null ? null : old.preNurseryTuitionHalfDay()),
                    pick(item.preNurseryTuitionFullDay(), old == null ? null : old.preNurseryTuitionFullDay()),
                    pick(item.preNurseryTuitionYear(), old == null ? null : old.preNurseryTuitionYear()),
                    pick(item.preNurseryQuota(), old == null ? null : old.preNurseryQuota()),
                    pick(item.campusArea(), old == null ? null : old.campusArea()),
                    pick(item.preNurseryAdmissionDate(), old == null ? null : old.preNurseryAdmissionDate()),
                    pick(item.genericFields(), old == null ? null : old.genericFields()),
                    pick(item.preNurseryTuitionMonthly(), old == null ? null : old.preNurseryTuitionMonthly())));
        }
        persist(Path.of(properties.getDataSync().getSchoolEnrichmentPath()), schools);
        return items.size();
    }

    /**
     * 批量冪等合併補習社補充數據並持久化。
     *
     * @param items 更新項清單
     * @return 處理項數
     */
    public synchronized int mergeTutoring(List<TutoringEnrichmentDTO> items) {
        for (TutoringEnrichmentDTO item : items) {
            TutoringEnrichmentVO old = tutoring.get(item.tutoringId());
            tutoring.put(item.tutoringId(), new TutoringEnrichmentVO(
                    pick(item.officialWebsite(), old == null ? null : old.officialWebsite()),
                    pick(item.socialLinks(), old == null ? null : old.socialLinks()),
                    pick(item.coreSubjects(), old == null ? null : old.coreSubjects()),
                    pick(item.classFormat(), old == null ? null : old.classFormat()),
                    pick(item.tutorBackgroundSummary(), old == null ? null : old.tutorBackgroundSummary()),
                    pick(item.referenceFeeRange(), old == null ? null : old.referenceFeeRange()),
                    pick(item.studentReviewSummary(), old == null ? null : old.studentReviewSummary()),
                    pick(item.studentReviewTags(), old == null ? null : old.studentReviewTags()),
                    pick(item.minedAt(), old == null ? null : old.minedAt()),
                    pick(item.status(), old == null ? null : old.status()),
                    pick(item.foundedYear(), old == null ? null : old.foundedYear()),
                    pick(item.phone(), old == null ? null : old.phone()),
                    pick(item.email(), old == null ? null : old.email()),
                    pick(item.branchInfo(), old == null ? null : old.branchInfo()),
                    pick(item.courseDetails(), old == null ? null : old.courseDetails()),
                    pick(item.classSize(), old == null ? null : old.classSize()),
                    pick(item.trialLessonInfo(), old == null ? null : old.trialLessonInfo()),
                    pick(item.facilities(), old == null ? null : old.facilities()),
                    pick(item.admissionInfo(), old == null ? null : old.admissionInfo()),
                    pick(item.fax(), old == null ? null : old.fax())));
        }
        persist(Path.of(properties.getDataSync().getTutoringEnrichmentPath()), tutoring);
        return items.size();
    }

    private <T> T pick(T incoming, T existing) {
        return incoming != null ? incoming : existing;
    }

    private <T> void loadSeed(String resource, TypeReference<Map<String, T>> type,
                              Map<String, T> target) {
        try (var in = getClass().getClassLoader().getResourceAsStream(resource)) {
            if (in != null) {
                target.putAll(objectMapper.readValue(in, type));
            }
        } catch (IOException e) {
            LOGGER.warn("Enrichment seed load failed, resource={}", resource);
        }
    }

    private <T> void loadFile(Path path, TypeReference<Map<String, T>> type,
                              Map<String, T> target) {
        try {
            if (Files.exists(path)) {
                target.putAll(objectMapper.readValue(path.toFile(), type));
            }
        } catch (IOException e) {
            LOGGER.warn("Enrichment load failed, path={}", path);
        }
    }

    private void persist(Path path, Map<String, ?> data) {
        try {
            Files.createDirectories(path.toAbsolutePath().getParent());
            Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), data);
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            LOGGER.warn("Enrichment persist failed, path={}", path);
        }
    }
}
