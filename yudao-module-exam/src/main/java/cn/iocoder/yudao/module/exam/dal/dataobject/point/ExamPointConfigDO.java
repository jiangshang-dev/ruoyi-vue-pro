package cn.iocoder.yudao.module.exam.dal.dataobject.point;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 考试积分配置 DO
 *
 * 对应表 exam_point_config，全局只有 id = 1 一行
 */
@TableName("exam_point_config")
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamPointConfigDO extends TenantBaseDO {

    /**
     * 配置编号，固定为 1
     */
    @TableId
    private Long id;
    /**
     * 是否开启积分体系
     */
    private Boolean enabled;
    /**
     * 每日登录积分
     */
    private Integer dailyLoginPoints;
    /**
     * 连续签到奖励周期（天）
     */
    private Integer streakCycleDays;
    /**
     * 连签满一个周期额外奖励积分
     */
    private Integer streak7BonusPoints;
    /**
     * 练习时每作答一题获得的积分
     */
    private Integer practiceQuestionPoints;
    /**
     * 练习时每答对一题额外获得的积分
     */
    private Integer practiceCorrectPoints;
    /**
     * 考试交卷参与积分
     */
    private Integer examSubmitPoints;
    /**
     * 考试达到及格分额外奖励积分
     */
    private Integer examPassBonusPoints;

}
