package cn.iocoder.yudao.module.exam.dal.dataobject.question;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 题目选项 DO
 *
 * 对应表 exam_question_option：仅选择题使用；isCorrect 便于构建答案，与 exam_question.answer 保持一致
 */
@TableName("exam_question_option")
@KeySequence("exam_question_option_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamQuestionOptionDO extends TenantBaseDO {

    /**
     * 选项编号
     */
    @TableId
    private Long id;
    /**
     * 题目编号，关联 exam_question.id
     */
    private Long questionId;
    /**
     * 选项标识，如：A、B、C、D
     */
    private String optionKey;
    /**
     * 选项内容（富文本 HTML）
     */
    private String content;
    /**
     * 是否为正确选项
     */
    private Boolean isCorrect;
    /**
     * 显示顺序
     */
    private Integer sort;
    /**
     * 选项级解析（说明该选项为何对/错）
     */
    private String analysis;

}
