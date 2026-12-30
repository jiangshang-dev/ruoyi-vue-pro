package cn.iocoder.yudao.module.exam.dal.dataobject.record;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import cn.iocoder.yudao.module.exam.enums.ExamRecordTypeEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 答题明细 DO
 *
 * questionContent / questionAnswer 为题干与标准答案快照，保证考后复盘不受题库变更影响；
 * hitPoints 存自动评分命中的得分点明细（JSON 数组），供阅卷老师参考
 */
@TableName("exam_answer")
@KeySequence("exam_answer_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamAnswerDO extends TenantBaseDO {

    /**
     * 答题编号
     */
    @TableId
    private Long id;
    /**
     * 记录编号，关联 exam_record.id
     */
    private Long recordId;
    /**
     * 记录类型（冗余，1 考试 2 练习）
     *
     * 枚举 {@link ExamRecordTypeEnum}
     */
    private Integer type;
    /**
     * 科目编号，关联 exam_subject.id
     */
    private Long subjectId;
    /**
     * 试卷题目编号，关联 exam_paper_question.id（练习时为空）
     */
    private Long paperQuestionId;
    /**
     * 题目编号，关联 exam_question.id
     */
    private Long questionId;
    /**
     * 所属案例材料题编号，0 表示无
     */
    private Long parentQuestionId;
    /**
     * 题型快照
     *
     * 枚举 {@link ExamQuestionTypeEnum}
     */
    private Integer questionType;
    /**
     * 题干快照
     */
    private String questionContent;
    /**
     * 标准答案快照
     */
    private String questionAnswer;
    /**
     * 考生作答内容；选择题存选项字母，主观题存文本
     */
    private String userAnswer;
    /**
     * 是否正确（客观题；主观题恒为 0，以得分为准）
     */
    private Boolean isCorrect;
    /**
     * 本题满分
     */
    private BigDecimal fullScore;
    /**
     * 自动评分得分（客观题比对 / 主观题关键词命中）
     */
    private BigDecimal autoScore;
    /**
     * 最终得分（人工复核后写入）
     */
    private BigDecimal score;
    /**
     * 命中的得分点明细（JSON）
     */
    private String hitPoints;
    /**
     * 阅卷状态（字典 exam_review_status：0 无需阅卷 10 待阅卷 20 已阅卷）
     */
    private Integer reviewStatus;
    /**
     * 阅卷人用户编号
     */
    private Long reviewUserId;
    /**
     * 阅卷时间
     */
    private LocalDateTime reviewTime;
    /**
     * 阅卷评语
     */
    private String reviewRemark;
    /**
     * 是否标记（考生标记待定）
     */
    private Boolean marked;
    /**
     * 题目顺序
     */
    private Integer sort;
    /**
     * 作答时间
     */
    private LocalDateTime answerTime;
    /**
     * 本题作答用时（秒）
     */
    private Long duration;

}
