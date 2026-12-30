package cn.iocoder.yudao.module.exam.dal.dataobject.knowledge;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 知识点 DO
 *
 * 对应表 exam_knowledge_point：按科目挂载的树形结构（章 → 节 → 考点）
 */
@TableName("exam_knowledge_point")
@KeySequence("exam_knowledge_point_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamKnowledgePointDO extends TenantBaseDO {

    /**
     * 知识点编号
     */
    @TableId
    private Long id;
    /**
     * 科目编号，关联 exam_subject.id
     */
    private Long subjectId;
    /**
     * 父知识点编号，0 表示一级知识点
     */
    private Long parentId;
    /**
     * 知识点名称
     */
    private String name;
    /**
     * 知识点编码
     */
    private String code;
    /**
     * 层级深度（从 1 开始）
     */
    private Integer depth;
    /**
     * 祖先链路，逗号分隔的编号，如：1001,1011
     */
    private String path;
    /**
     * 知识点说明 / 考纲要求
     */
    private String description;
    /**
     * 题目数量（冗余统计）
     */
    private Integer questionCount;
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
