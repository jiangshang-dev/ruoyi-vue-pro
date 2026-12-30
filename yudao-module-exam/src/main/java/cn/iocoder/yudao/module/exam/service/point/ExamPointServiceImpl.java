package cn.iocoder.yudao.module.exam.service.point;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.controller.admin.point.vo.ExamPointConfigSaveReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.point.vo.ExamPointRecordPageReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamLearnerProfileDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamPointConfigDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamPointRecordDO;
import cn.iocoder.yudao.module.exam.dal.mysql.point.ExamLearnerProfileMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.point.ExamPointConfigMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.point.ExamPointRecordMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;

/**
 * 考试积分 Service 实现类
 */
@Service
@Validated
@Slf4j
public class ExamPointServiceImpl implements ExamPointService {

    /**
     * 全局唯一积分配置编号
     */
    private static final Long CONFIG_ID = 1L;

    @Resource
    private ExamPointConfigMapper examPointConfigMapper;
    @Resource
    private ExamLearnerProfileMapper examLearnerProfileMapper;
    @Resource
    private ExamPointRecordMapper examPointRecordMapper;

    @Override
    public ExamPointConfigDO getConfig() {
        ExamPointConfigDO config = examPointConfigMapper.selectById(CONFIG_ID);
        if (config != null) {
            return config;
        }
        // 配置行不存在：返回代码内默认值，并尝试初始化一行（并发下唯一主键冲突时回查）
        config = buildDefaultConfig();
        try {
            examPointConfigMapper.insert(config);
        } catch (DuplicateKeyException e) {
            ExamPointConfigDO exists = examPointConfigMapper.selectById(CONFIG_ID);
            if (exists != null) {
                return exists;
            }
        }
        return config;
    }

    @Override
    public Long saveConfig(ExamPointConfigSaveReqVO reqVO) {
        ExamPointConfigDO config = BeanUtils.toBean(reqVO, ExamPointConfigDO.class);
        config.setId(CONFIG_ID); // 固定单行
        if (examPointConfigMapper.selectById(CONFIG_ID) == null) {
            examPointConfigMapper.insert(config);
        } else {
            examPointConfigMapper.updateById(config);
        }
        return CONFIG_ID;
    }

    @Override
    public PageResult<ExamPointRecordDO> getPointRecordPage(ExamPointRecordPageReqVO reqVO) {
        return examPointRecordMapper.selectPage(reqVO, new LambdaQueryWrapperX<ExamPointRecordDO>()
                .eqIfPresent(ExamPointRecordDO::getUserId, reqVO.getUserId())
                .eqIfPresent(ExamPointRecordDO::getType, reqVO.getType())
                .orderByDesc(ExamPointRecordDO::getId));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void grantDailyLogin(Long userId, LocalDate date) {
        ExamPointConfigDO config = getConfig();
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            return;
        }
        ExamLearnerProfileDO profile = getOrCreateProfile(userId);
        // 幂等：当天已发放过每日登录积分则直接跳过
        if (date.equals(profile.getLastRewardDate())) {
            return;
        }
        // 连签天数：昨天有登录/奖励记录则 +1，否则重置为 1
        int continuousDays = date.minusDays(1).equals(profile.getLastLoginDate())
                ? defaultZero(profile.getContinuousDays()) + 1 : 1;
        profile.setContinuousDays(continuousDays);
        profile.setLastLoginDate(date);
        profile.setLastRewardDate(date);
        // 每日登录积分
        award(profile, defaultZero(config.getDailyLoginPoints()), TYPE_DAILY_LOGIN,
                "daily:" + date, "每日登录积分", "连续签到第 " + continuousDays + " 天");
        // 连签满一个周期的额外奖励（如每 7 天发一次）
        Integer cycleDays = config.getStreakCycleDays();
        if (cycleDays != null && cycleDays > 0 && continuousDays % cycleDays == 0) {
            award(profile, defaultZero(config.getStreak7BonusPoints()), TYPE_STREAK_BONUS,
                    "streak" + cycleDays + ":" + date,
                    "连续签到 " + cycleDays + " 天奖励",
                    "连续签到第 " + continuousDays + " 天，获得周期奖励");
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void grantPracticeOnSubmit(Long userId, Long recordId, Integer answeredCount, Integer correctCount) {
        ExamPointConfigDO config = getConfig();
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            return;
        }
        String bizId = "practice:" + recordId;
        // 幂等：同一练习记录只发一次
        if (examPointRecordMapper.selectByUserTypeBiz(userId, TYPE_PRACTICE, bizId) != null) {
            return;
        }
        int answered = answeredCount == null ? 0 : answeredCount;
        int correct = correctCount == null ? 0 : correctCount;
        int points = answered * defaultZero(config.getPracticeQuestionPoints())
                + correct * defaultZero(config.getPracticeCorrectPoints());
        if (points <= 0) {
            return;
        }
        ExamLearnerProfileDO profile = getOrCreateProfile(userId);
        award(profile, points, TYPE_PRACTICE, bizId, "练习提交积分",
                "作答 " + answered + " 题，答对 " + correct + " 题");
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void grantExamOnSubmit(Long userId, Long recordId, Boolean passed) {
        ExamPointConfigDO config = getConfig();
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            return;
        }
        ExamLearnerProfileDO profile = getOrCreateProfile(userId);
        // 考试交卷参与分
        award(profile, defaultZero(config.getExamSubmitPoints()), TYPE_EXAM,
                "exam:" + recordId, "考试交卷积分", "完成考试交卷");
        // 考试及格额外奖励
        if (Boolean.TRUE.equals(passed)) {
            award(profile, defaultZero(config.getExamPassBonusPoints()), TYPE_EXAM_PASS,
                    "pass:" + recordId, "考试通过奖励", "本次考试达到及格分");
        }
    }

    /**
     * 发放一笔积分：写流水并累加档案总积分。内部已做幂等与非正数过滤。
     *
     * @param profile 学员档案（会同步更新 totalPoints）
     * @param points  积分变动值
     * @param type    积分类型
     * @param bizId   业务编号
     * @param title   流水标题
     * @param remark  备注
     */
    private void award(ExamLearnerProfileDO profile, int points, String type, String bizId,
                       String title, String remark) {
        if (points <= 0) {
            return;
        }
        if (examPointRecordMapper.selectByUserTypeBiz(profile.getUserId(), type, bizId) != null) {
            return;
        }
        int balanceAfter = defaultZero(profile.getTotalPoints()) + points;
        ExamPointRecordDO record = new ExamPointRecordDO();
        record.setUserId(profile.getUserId());
        record.setChangePoints(points);
        record.setBalanceAfter(balanceAfter);
        record.setType(type);
        record.setBizId(bizId);
        record.setTitle(title);
        record.setRemark(remark);
        examPointRecordMapper.insert(record);
        // 更新档案总积分；profile 上的连签/日期等字段由调用方提前设置好，此处一并持久化
        profile.setTotalPoints(balanceAfter);
        examLearnerProfileMapper.updateById(profile);
    }

    /**
     * 获取学员档案，不存在则懒创建（user_id 唯一索引兜底并发）
     */
    private ExamLearnerProfileDO getOrCreateProfile(Long userId) {
        ExamLearnerProfileDO profile = examLearnerProfileMapper.selectByUserId(userId);
        if (profile != null) {
            return profile;
        }
        profile = new ExamLearnerProfileDO();
        profile.setUserId(userId);
        profile.setIntroduction("");
        profile.setTotalPoints(0);
        profile.setContinuousDays(0);
        try {
            examLearnerProfileMapper.insert(profile);
        } catch (DuplicateKeyException e) {
            profile = examLearnerProfileMapper.selectByUserId(userId);
        }
        return profile;
    }

    private static ExamPointConfigDO buildDefaultConfig() {
        ExamPointConfigDO config = new ExamPointConfigDO();
        config.setId(CONFIG_ID);
        config.setEnabled(Boolean.TRUE);
        config.setDailyLoginPoints(5);
        config.setStreakCycleDays(7);
        config.setStreak7BonusPoints(20);
        config.setPracticeQuestionPoints(2);
        config.setPracticeCorrectPoints(3);
        config.setExamSubmitPoints(10);
        config.setExamPassBonusPoints(30);
        return config;
    }

    private static int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }

}
