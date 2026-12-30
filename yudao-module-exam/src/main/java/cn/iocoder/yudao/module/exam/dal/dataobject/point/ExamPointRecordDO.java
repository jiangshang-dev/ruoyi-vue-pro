package cn.iocoder.yudao.module.exam.dal.dataobject.point;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 考试积分流水 DO
 *
 * 对应表 exam_point_record。
 * 唯一索引 uk_user_biz_type(user_id, type, biz_id, tenant_id) 保证同一业务幂等发放。
 */
@TableName("exam_point_record")
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamPointRecordDO extends TenantBaseDO {

    /**
     * 流水编号
     */
    @TableId
    private Long id;
    /**
     * 学员用户编号，关联 system_users.id
     */
    private Long userId;
    /**
     * 积分变动值（正数为获得，负数为扣减）
     */
    private Integer changePoints;
    /**
     * 变动后积分余额
     */
    private Integer balanceAfter;
    /**
     * 积分类型
     *
     * 枚举值：daily_login 每日登录 / streak_bonus 连签奖励 / practice 练习 /
     * exam 考试 / exam_pass 考试通过 / admin_adjust 管理调整
     */
    private String type;
    /**
     * 业务编号，例如 daily:2026-12-30、practice:1001、exam:1002、pass:1002
     */
    private String bizId;
    /**
     * 流水标题
     */
    private String title;
    /**
     * 备注
     */
    private String remark;

}
