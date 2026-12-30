package cn.iocoder.yudao.module.exam.dal.dataobject.wrongquestion;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 错题本 DO
 *
 * 按 用户 + 题目 维度聚合，答错累加、答对累加，并支持手动标记已掌握
 */
@TableName("exam_wrong_question")
@KeySequence("exam_wrong_question_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamWrongQuestionDO extends TenantBaseDO {

    /**
     * 错题编号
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
     * 知识点编号（冗余，便于按知识点复习），关联 exam_knowledge_point.id
     */
    private Long knowledgePointId;
    /**
     * 题目编号，关联 exam_question.id
     */
    private Long questionId;
    /**
     * 答错次数
     */
    private Integer wrongCount;
    /**
     * 答对次数（纠错次数）
     */
    private Integer correctCount;
    /**
     * 最近答错时间
     */
    private LocalDateTime lastWrongTime;
    /**
     * 最近一次错误答案
     */
    private String lastAnswer;
    /**
     * 是否已掌握
     */
    private Boolean mastered;
    /**
     * 备注
     */
    private String remark;

}
