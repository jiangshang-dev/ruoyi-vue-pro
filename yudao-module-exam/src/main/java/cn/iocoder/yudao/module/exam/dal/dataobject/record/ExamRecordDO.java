package cn.iocoder.yudao.module.exam.dal.dataobject.record;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.exam.enums.ExamRecordTypeEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 考试 / 练习记录 DO
 *
 * 一次作答的会话头：type=1 考试时 paperId 必填、deadlineTime 为交卷截止时间；
 * type=2 练习时 paperId 为空、practiceMode + knowledgePointIds 描述练习范围
 */
@TableName("exam_record")
@KeySequence("exam_record_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamRecordDO extends TenantBaseDO {

    /**
     * 记录编号
     */
    @TableId
    private Long id;
    /**
     * 记录类型（1 考试 2 练习）
     *
     * 枚举 {@link ExamRecordTypeEnum}
     */
    private Integer type;
    /**
     * 科目编号，关联 exam_subject.id
     */
    private Long subjectId;
    /**
     * 试卷编号，关联 exam_paper.id（练习时为空）
     */
    private Long paperId;
    /**
     * 试卷名称快照
     */
    private String paperName;
    /**
     * 练习模式（字典 exam_practice_mode：1 章节练习 2 随机练习 3 真题练习 4 错题重做 5 收藏练习）
     */
    private Integer practiceMode;
    /**
     * 练习范围知识点编号，逗号分隔
     */
    private String knowledgePointIds;
    /**
     * 考生用户编号，关联 system_users.id
     */
    private Long userId;
    /**
     * 考生昵称快照（后台列表展示用）
     */
    private String userNickname;
    /**
     * 记录状态（字典 exam_record_status：0 作答中 10 待阅卷 20 已完成 30 已过期）
     */
    private Integer status;
    /**
     * 开始作答时间
     */
    private LocalDateTime beginTime;
    /**
     * 交卷时间
     */
    private LocalDateTime submitTime;
    /**
     * 截止时间（考试限时用）
     */
    private LocalDateTime deadlineTime;
    /**
     * 作答用时（秒）
     */
    private Long duration;
    /**
     * 题目数量
     */
    private Integer questionCount;
    /**
     * 已作答题数
     */
    private Integer answerCount;
    /**
     * 答对题数（客观题）
     */
    private Integer correctCount;
    /**
     * 答错题数（客观题）
     */
    private Integer wrongCount;
    /**
     * 客观题得分
     */
    private BigDecimal objectiveScore;
    /**
     * 主观题自动评分合计
     */
    private BigDecimal subjectiveAutoScore;
    /**
     * 主观题最终得分（人工复核后）
     */
    private BigDecimal subjectiveScore;
    /**
     * 总得分（客观题 + 主观题最终得分）
     */
    private BigDecimal totalScore;
    /**
     * 总分
     */
    private BigDecimal fullScore;
    /**
     * 及格分
     */
    private BigDecimal passScore;
    /**
     * 是否通过
     */
    private Boolean passed;
    /**
     * 阅卷状态（字典 exam_review_status：0 无需阅卷 10 待阅卷 20 已阅卷）
     */
    private Integer reviewStatus;
    /**
     * 阅卷人用户编号
     */
    private Long reviewUserId;
    /**
     * 阅卷完成时间
     */
    private LocalDateTime reviewTime;
    /**
     * 作答 IP
     */
    private String ip;

}
