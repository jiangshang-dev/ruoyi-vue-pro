package cn.iocoder.yudao.module.exam.service.statistics;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamQuestionTypeStatRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamSubjectQuestionStatRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamTrendRespVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamLearnerProfileDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamPointRecordDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamRecordDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.dal.mysql.knowledge.ExamKnowledgePointMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.paper.ExamPaperMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.point.ExamLearnerProfileMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.point.ExamPointRecordMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.record.ExamRecordMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.subject.ExamSubjectMapper;
import cn.iocoder.yudao.module.exam.service.point.ExamPointService;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import cn.iocoder.yudao.module.exam.enums.ExamRecordStatusEnum;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考试数据看板统计 Service 实现类
 *
 * 说明：分组统计使用 MyBatis-Plus QueryWrapper 的 selectMaps，
 * 租户条件与逻辑删除条件由多租户 / 逻辑删除插件自动追加，不手写 @Select。
 */
@Service
public class ExamStatisticsServiceImpl implements ExamStatisticsService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String UNCLASSIFIED_SUBJECT_NAME = "未分类";

    @Resource
    private ExamSubjectMapper examSubjectMapper;
    @Resource
    private ExamKnowledgePointMapper examKnowledgePointMapper;
    @Resource
    private ExamQuestionMapper examQuestionMapper;
    @Resource
    private ExamPaperMapper examPaperMapper;
    @Resource
    private ExamRecordMapper examRecordMapper;
    @Resource
    private ExamLearnerProfileMapper examLearnerProfileMapper;
    @Resource
    private ExamPointRecordMapper examPointRecordMapper;

    @Override
    public ExamStatisticsOverviewRespVO getOverview() {
        ExamStatisticsOverviewRespVO respVO = new ExamStatisticsOverviewRespVO();
        respVO.setLearnerCount(examLearnerProfileMapper.selectCount());
        respVO.setSubjectCount(examSubjectMapper.selectCount());
        respVO.setKnowledgePointCount(examKnowledgePointMapper.selectCount());
        respVO.setQuestionCount(examQuestionMapper.selectCount());
        respVO.setPaperCount(examPaperMapper.selectCount());
        respVO.setRecordCount(examRecordMapper.selectCount());
        // 待人工阅卷：记录状态为「待阅卷」（当前枚举无独立「阅卷中」状态）
        respVO.setPendingReviewCount(examRecordMapper.selectCount(
                ExamRecordDO::getStatus, ExamRecordStatusEnum.PENDING_REVIEW.getStatus()));

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        // 今日考试/练习记录数
        respVO.setTodayExamCount(examRecordMapper.selectCount(new LambdaQueryWrapperX<ExamRecordDO>()
                .ge(ExamRecordDO::getCreateTime, todayStart)));

        // 今日活跃学员：今日有考试记录的用户 ∪ 今日获得每日登录流水的用户，Java 合并去重
        Set<Long> activeUserIds = new HashSet<>();
        examRecordMapper.selectList(new LambdaQueryWrapperX<ExamRecordDO>()
                        .select(ExamRecordDO::getUserId)
                        .ge(ExamRecordDO::getCreateTime, todayStart))
                .forEach(record -> {
                    if (record.getUserId() != null) {
                        activeUserIds.add(record.getUserId());
                    }
                });
        examPointRecordMapper.selectList(new LambdaQueryWrapperX<ExamPointRecordDO>()
                        .select(ExamPointRecordDO::getUserId)
                        .eq(ExamPointRecordDO::getType, ExamPointService.TYPE_DAILY_LOGIN)
                        .ge(ExamPointRecordDO::getCreateTime, todayStart))
                .forEach(record -> {
                    if (record.getUserId() != null) {
                        activeUserIds.add(record.getUserId());
                    }
                });
        respVO.setTodayActiveLearnerCount((long) activeUserIds.size());

        // 今日发放积分总数（简单求和全部流水，含可能的负数调整）
        List<ExamPointRecordDO> todayPointRecords = examPointRecordMapper.selectList(
                new LambdaQueryWrapperX<ExamPointRecordDO>()
                        .ge(ExamPointRecordDO::getCreateTime, todayStart));
        long todayPoints = todayPointRecords.stream()
                .mapToLong(record -> record.getChangePoints() == null ? 0L : record.getChangePoints())
                .sum();
        respVO.setTodayPointsAwarded(todayPoints);
        return respVO;
    }

    @Override
    public List<ExamQuestionTypeStatRespVO> getQuestionTypeStatistics() {
        QueryWrapper<ExamQuestionDO> queryWrapper = new QueryWrapper<>();
        queryWrapper.select("type", "COUNT(*) AS cnt").groupBy("type");
        List<Map<String, Object>> maps = examQuestionMapper.selectMaps(queryWrapper);
        List<ExamQuestionTypeStatRespVO> result = new ArrayList<>(maps.size());
        for (Map<String, Object> row : maps) {
            Integer type = toInt(row.get("type"));
            ExamQuestionTypeStatRespVO stat = new ExamQuestionTypeStatRespVO();
            stat.setType(type);
            ExamQuestionTypeEnum typeEnum = ExamQuestionTypeEnum.valueOf(type);
            stat.setTypeName(typeEnum == null ? "未知类型" : typeEnum.getName());
            stat.setCount(toLong(row.get("cnt")));
            result.add(stat);
        }
        return result;
    }

    @Override
    public List<ExamSubjectQuestionStatRespVO> getSubjectQuestionStatistics() {
        QueryWrapper<ExamQuestionDO> queryWrapper = new QueryWrapper<>();
        queryWrapper.select("subject_id AS subjectId", "COUNT(*) AS cnt")
                .groupBy("subject_id")
                .orderByDesc("cnt")
                .last("LIMIT 15");
        List<Map<String, Object>> maps = examQuestionMapper.selectMaps(queryWrapper);
        // 批量查询科目名称，避免 N+1
        Set<Long> subjectIds = maps.stream()
                .map(row -> toLong(row.get("subjectId")))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> subjectNameMap = new HashMap<>();
        if (!subjectIds.isEmpty()) {
            examSubjectMapper.selectByIds(subjectIds).forEach(subject ->
                    subjectNameMap.put(subject.getId(), subject.getName()));
        }
        List<ExamSubjectQuestionStatRespVO> result = new ArrayList<>(maps.size());
        for (Map<String, Object> row : maps) {
            Long subjectId = toLong(row.get("subjectId"));
            ExamSubjectQuestionStatRespVO stat = new ExamSubjectQuestionStatRespVO();
            stat.setSubjectId(subjectId);
            stat.setSubjectName(subjectId == null
                    ? UNCLASSIFIED_SUBJECT_NAME
                    : subjectNameMap.getOrDefault(subjectId, UNCLASSIFIED_SUBJECT_NAME));
            stat.setCount(toLong(row.get("cnt")));
            result.add(stat);
        }
        return result;
    }

    @Override
    public List<ExamTrendRespVO> getTrend(Integer days) {
        // 只允许 7 或 30，其他值（含 null）按 7 处理
        int rangeDays = days != null && days == 30 ? 30 : 7;
        LocalDate startDate = LocalDate.now().minusDays(rangeDays - 1L);
        // 按日期分组统计
        Map<String, Long> examCountMap = selectDateGroupCount(examRecordMapper, null, startDate);
        Map<String, Long> newLearnerMap = selectDateGroupCount(examLearnerProfileMapper, null, startDate);
        Map<String, Long> pointsMap = selectDateGroupCount(examPointRecordMapper, "change_points", startDate);
        // 遍历日期区间补零
        List<ExamTrendRespVO> result = new ArrayList<>(rangeDays);
        for (int i = 0; i < rangeDays; i++) {
            LocalDate date = startDate.plusDays(i);
            String dateText = DATE_FORMATTER.format(date);
            ExamTrendRespVO trend = new ExamTrendRespVO();
            trend.setDate(dateText);
            trend.setExamCount(examCountMap.getOrDefault(dateText, 0L));
            trend.setNewLearnerCount(newLearnerMap.getOrDefault(dateText, 0L));
            trend.setPointsAwarded(pointsMap.getOrDefault(dateText, 0L));
            result.add(trend);
        }
        return result;
    }

    /**
     * 按 DATE(create_time) 分组统计数量或某列求和。
     *
     * @param mapper     Mapper
     * @param sumColumn  为 null 时 COUNT(*)；否则 SUM(该列)
     * @param startDate  起始日期（含当天零点）
     * @return key 为 yyyy-MM-dd，value 为统计值
     */
    private <T> Map<String, Long> selectDateGroupCount(BaseMapperX<T> mapper, String sumColumn, LocalDate startDate) {
        QueryWrapper<T> queryWrapper = new QueryWrapper<>();
        if (sumColumn == null) {
            queryWrapper.select("DATE(create_time) AS d", "COUNT(*) AS v");
        } else {
            // 仅允许代码内硬编码列名（当前只有 change_points），不存在注入风险
            queryWrapper.select("DATE(create_time) AS d", "IFNULL(SUM(" + sumColumn + "), 0) AS v");
        }
        queryWrapper.ge("create_time", startDate.atStartOfDay())
                .groupBy("DATE(create_time)");
        List<Map<String, Object>> maps = mapper.selectMaps(queryWrapper);
        Map<String, Long> result = new HashMap<>(maps.size());
        for (Map<String, Object> row : maps) {
            Object dateValue = row.get("d");
            Object countValue = row.get("v");
            if (dateValue != null) {
                result.put(dateValue.toString(), toLong(countValue));
            }
        }
        return result;
    }

    private static Long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return Long.parseLong(value.toString());
    }

    private static Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.valueOf(value.toString());
    }

}
