package cn.iocoder.yudao.module.exam.dal.dataobject.point;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 考试学员档案 DO
 *
 * 对应表 exam_learner_profile，每个 system_users 用户最多一行（user_id 唯一）
 */
@TableName("exam_learner_profile")
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamLearnerProfileDO extends TenantBaseDO {

    /**
     * 档案编号
     */
    @TableId
    private Long id;
    /**
     * 学员用户编号，关联 system_users.id
     */
    private Long userId;
    /**
     * 个人简介
     */
    private String introduction;
    /**
     * 累计总积分
     */
    private Integer totalPoints;
    /**
     * 连续签到天数
     */
    private Integer continuousDays;
    /**
     * 最近一次登录日期
     */
    private LocalDate lastLoginDate;
    /**
     * 最近一次发放每日登录积分的日期
     */
    private LocalDate lastRewardDate;

}
