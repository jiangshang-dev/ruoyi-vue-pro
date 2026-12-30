package cn.iocoder.yudao.module.exam.service.point;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.point.vo.ExamPointConfigSaveReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.point.vo.ExamPointRecordPageReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamPointConfigDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamPointRecordDO;

import java.time.LocalDate;

/**
 * 考试积分 Service 接口
 *
 * 所有发放方法均按「用户 + 类型 + 业务编号」幂等，且积分余额变更与流水写入在同一事务内。
 */
public interface ExamPointService {

    /** 积分类型：每日登录 */
    String TYPE_DAILY_LOGIN = "daily_login";
    /** 积分类型：连签周期奖励 */
    String TYPE_STREAK_BONUS = "streak_bonus";
    /** 积分类型：练习提交 */
    String TYPE_PRACTICE = "practice";
    /** 积分类型：考试交卷参与 */
    String TYPE_EXAM = "exam";
    /** 积分类型：考试通过奖励 */
    String TYPE_EXAM_PASS = "exam_pass";
    /** 积分类型：管理端调整 */
    String TYPE_ADMIN_ADJUST = "admin_adjust";

    /**
     * 获取积分配置（id 固定为 1；不存在时返回默认值并尝试落库）
     *
     * @return 积分配置
     */
    ExamPointConfigDO getConfig();

    /**
     * 保存（新增或更新）积分配置，id 固定为 1
     *
     * @param reqVO 配置
     * @return 配置编号
     */
    Long saveConfig(ExamPointConfigSaveReqVO reqVO);

    /**
     * 积分流水分页
     *
     * @param reqVO 分页与筛选参数
     * @return 流水分页
     */
    PageResult<ExamPointRecordDO> getPointRecordPage(ExamPointRecordPageReqVO reqVO);

    /**
     * 每日登录 / 连签积分（幂等：同一天只发放一次）
     *
     * @param userId 学员用户编号
     * @param date   登录日期
     */
    void grantDailyLogin(Long userId, LocalDate date);

    /**
     * 练习交卷积分：作答总题数 * 单题积分 + 答对题数 * 答对额外积分，合并为一条流水（按 recordId 幂等）
     *
     * @param userId        学员用户编号
     * @param recordId      考试记录编号
     * @param answeredCount 作答题数
     * @param correctCount  答对题数
     */
    void grantPracticeOnSubmit(Long userId, Long recordId, Integer answeredCount, Integer correctCount);

    /**
     * 考试交卷积分：交卷参与分一条；及格时再发通过奖励一条（按 recordId 分别幂等）
     *
     * @param userId   学员用户编号
     * @param recordId 考试记录编号
     * @param passed   是否及格
     */
    void grantExamOnSubmit(Long userId, Long recordId, Boolean passed);

}
