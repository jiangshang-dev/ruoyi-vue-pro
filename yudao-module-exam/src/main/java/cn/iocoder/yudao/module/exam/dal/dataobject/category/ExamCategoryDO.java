package cn.iocoder.yudao.module.exam.dal.dataobject.category;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 考试大类 DO
 *
 * 对应表 exam_category：软考 / 高考 / 考研 / 中考 ...
 */
@TableName("exam_category")
@KeySequence("exam_category_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamCategoryDO extends TenantBaseDO {

    /**
     * 考试大类编号
     */
    @TableId
    private Long id;
    /**
     * 大类名称，如：软件水平考试（软考）
     */
    private String name;
    /**
     * 大类编码，如：ruankao、gaokao、kaoyan
     */
    private String code;
    /**
     * 大类图标
     */
    private String icon;
    /**
     * 大类描述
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
