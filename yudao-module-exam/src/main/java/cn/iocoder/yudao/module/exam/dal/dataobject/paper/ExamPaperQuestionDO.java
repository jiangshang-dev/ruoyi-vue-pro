package cn.iocoder.yudao.module.exam.dal.dataobject.paper;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 试卷题目 DO
 *
 * 对应表 exam_paper_question：组卷结果，score 为该题在本卷中的分值，可覆盖 exam_question.score
 */
@TableName("exam_paper_question")
@KeySequence("exam_paper_question_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamPaperQuestionDO extends TenantBaseDO {

    /**
     * 试卷题目编号
     */
    @TableId
    private Long id;
    /**
     * 试卷编号，关联 exam_paper.id
     */
    private Long paperId;
    /**
     * 题目编号，关联 exam_question.id
     */
    private Long questionId;
    /**
     * 该题在本卷中的分值
     */
    private BigDecimal score;
    /**
     * 大题 / 部分名称，如：单项选择题
     */
    private String section;
    /**
     * 题目顺序
     */
    private Integer sort;

}
