package cn.iocoder.yudao.module.exam.dal.dataobject.favorite;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 题目收藏 DO
 *
 * 按 用户 + 题目 维度，支持收藏练习
 */
@TableName("exam_question_favorite")
@KeySequence("exam_question_favorite_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamQuestionFavoriteDO extends TenantBaseDO {

    /**
     * 收藏编号
     */
    @TableId
    private Long id;
    /**
     * 用户编号，关联 system_users.id
     */
    private Long userId;
    /**
     * 科目编号，关联 exam_subject.id
     */
    private Long subjectId;
    /**
     * 题目编号，关联 exam_question.id
     */
    private Long questionId;

}
