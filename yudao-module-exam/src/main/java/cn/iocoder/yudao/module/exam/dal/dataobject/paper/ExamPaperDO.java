package cn.iocoder.yudao.module.exam.dal.dataobject.paper;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.exam.enums.ExamCompositionModeEnum;
import cn.iocoder.yudao.module.exam.enums.ExamDifficultyEnum;
import cn.iocoder.yudao.module.exam.enums.ExamPaperTypeEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 试卷 DO
 *
 * compositionMode=1 手动组卷（题目直接来自 exam_paper_question）；
 * compositionMode=2 规则组卷（rules 存 JSON 规则，生成时落库到 exam_paper_question）
 */
@TableName("exam_paper")
@KeySequence("exam_paper_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamPaperDO extends TenantBaseDO {

    /**
     * 试卷编号
     */
    @TableId
    private Long id;
    /**
     * 考试大类编号，关联 exam_category.id（冗余，便于筛选）
     */
    private Long categoryId;
    /**
     * 科目编号，关联 exam_subject.id
     */
    private Long subjectId;
    /**
     * 试卷名称
     */
    private String name;
    /**
     * 试卷类型（1 历年真题 2 模拟试卷 3 章节练习 4 专项训练 5 每日一练）
     *
     * 枚举 {@link ExamPaperTypeEnum}
     */
    private Integer type;
    /**
     * 真题年份，如 2025
     */
    private Integer year;
    /**
     * 考试时长（分钟），0 表示不限时
     */
    private Integer duration;
    /**
     * 试卷总分
     */
    private BigDecimal fullScore;
    /**
     * 及格分
     */
    private BigDecimal passScore;
    /**
     * 题目数量
     */
    private Integer questionCount;
    /**
     * 试卷难度
     *
     * 枚举 {@link ExamDifficultyEnum}
     */
    private Integer difficulty;
    /**
     * 组卷方式（1 手动组卷 2 规则组卷）
     *
     * 枚举 {@link ExamCompositionModeEnum}
     */
    private Integer compositionMode;
    /**
     * 规则组卷配置（JSON，如按知识点抽题比例、题型配比）
     */
    private String rules;
    /**
     * 是否题目乱序
     */
    private Boolean shuffleQuestion;
    /**
     * 是否选项乱序
     */
    private Boolean shuffleOption;
    /**
     * 答案展示时机（字典 exam_show_answer_mode：1 交卷后立即 2 考试结束后 3 不展示）
     */
    private Integer showAnswerMode;
    /**
     * 发布时间
     */
    private LocalDateTime publishTime;
    /**
     * 参考次数（冗余统计）
     */
    private Integer examCount;
    /**
     * 试卷说明
     */
    private String description;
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
