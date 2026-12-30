package cn.iocoder.yudao.module.exam.dal.dataobject.subject;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.exam.enums.ExamSubjectGradeEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 考试科目 DO
 *
 * 对应表 exam_subject：软件设计师、系统架构设计师 ...
 */
@TableName("exam_subject")
@KeySequence("exam_subject_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamSubjectDO extends TenantBaseDO {

    /**
     * 科目编号
     */
    @TableId
    private Long id;
    /**
     * 考试大类编号，关联 exam_category.id
     */
    private Long categoryId;
    /**
     * 科目名称，如：软件设计师
     */
    private String name;
    /**
     * 科目编码，如：ruankao-se
     */
    private String code;
    /**
     * 科目级别（0 不区分 1 初级 2 中级 3 高级）
     *
     * 枚举 {@link ExamSubjectGradeEnum}
     */
    private Integer grade;
    /**
     * 科目封面图
     */
    private String coverUrl;
    /**
     * 科目简介（考试形式、题型、分值说明等）
     */
    private String description;
    /**
     * 题目数量（冗余统计，题目变更时刷新）
     */
    private Integer questionCount;
    /**
     * 试卷数量（冗余统计，试卷变更时刷新）
     */
    private Integer paperCount;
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
