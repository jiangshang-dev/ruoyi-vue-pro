package cn.iocoder.yudao.module.exam.dal.dataobject.question;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 主观题得分点 DO
 *
 * 对应表 exam_question_point：关键词自动评分规则，一个案例小问可配置多个得分点
 */
@TableName("exam_question_point")
@KeySequence("exam_question_point_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamQuestionPointDO extends TenantBaseDO {

    /**
     * 得分点编号
     */
    @TableId
    private Long id;
    /**
     * 题目编号，关联 exam_question.id（案例小问 / 论文题）
     */
    private Long questionId;
    /**
     * 得分点描述，如：指出应采用 B/S 架构
     */
    private String content;
    /**
     * 关键词，多个用英文逗号分隔，如：B/S,浏览器/服务器,B/S架构
     */
    private String keywords;
    /**
     * 关键词匹配方式（字典 exam_keyword_mode：1 任一命中 2 全部命中 3 正则匹配）
     */
    private Integer keywordMode;
    /**
     * 该得分点分值
     */
    private BigDecimal score;
    /**
     * 是否必须命中（未命中则该得分点不计分，用于关键结论项）
     */
    private Boolean mustHit;
    /**
     * 显示顺序
     */
    private Integer sort;

}
