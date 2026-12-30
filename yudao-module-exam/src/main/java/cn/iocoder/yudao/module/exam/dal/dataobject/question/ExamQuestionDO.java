package cn.iocoder.yudao.module.exam.dal.dataobject.question;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.exam.enums.ExamDifficultyEnum;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionSourceEnum;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 题目 DO
 *
 * type=5 为案例材料（容器题，content 存案例背景材料），其子问 type=6 通过 parentId 关联
 */
@TableName("exam_question")
@KeySequence("exam_question_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamQuestionDO extends TenantBaseDO {

    /**
     * 题目编号
     */
    @TableId
    private Long id;
    /**
     * 科目编号，关联 exam_subject.id
     */
    private Long subjectId;
    /**
     * 主知识点编号，关联 exam_knowledge_point.id
     */
    private Long knowledgePointId;
    /**
     * 父题目编号，0 表示独立题目；案例小问指向案例材料题
     */
    private Long parentId;
    /**
     * 题目类型（1 单选 2 多选 3 判断 4 填空 5 案例材料 6 案例小问 7 论文）
     *
     * 枚举 {@link ExamQuestionTypeEnum}
     */
    private Integer type;
    /**
     * 难度（1 容易 2 中等 3 困难）
     *
     * 枚举 {@link ExamDifficultyEnum}
     */
    private Integer difficulty;
    /**
     * 题干（富文本 HTML）；案例材料题存背景材料
     */
    private String content;
    /**
     * 标准答案；客观题存选项字母 / 判断值 / 填空答案，主观题存参考答案要点
     */
    private String answer;
    /**
     * 答案解析（富文本 HTML）
     */
    private String analysis;
    /**
     * 建议分值（组卷时可覆盖；案例材料题为其小问分值之和）
     */
    private BigDecimal score;
    /**
     * 题目来源（1 历年真题 2 模拟试题 3 教材习题 4 自编题目）
     *
     * 枚举 {@link ExamQuestionSourceEnum}
     */
    private Integer source;
    /**
     * 真题年份，如 2025
     */
    private Integer sourceYear;
    /**
     * 真题出处，如：2025 年上半年 上午卷
     */
    private String sourcePaper;
    /**
     * 标签，逗号分隔，如：软考中级,高频考点
     */
    private String tags;
    /**
     * 是否启用关键词自动评分（主观题）
     */
    private Boolean autoScoreEnable;
    /**
     * 累计作答次数（冗余统计）
     */
    private Integer answerCount;
    /**
     * 累计答对次数（客观题，冗余统计）
     */
    private Integer correctCount;
    /**
     * 正确率（百分比，冗余统计）
     */
    private BigDecimal correctRate;
    /**
     * 显示顺序
     */
    private Integer sort;
    /**
     * 状态（0 开启 1 关闭）
     *
     * 枚举 {@link CommonStatusEnum}
     */
    private Integer status;

}
