package cn.iocoder.yudao.module.exam.controller.admin.point.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "管理后台 - 积分流水分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class ExamPointRecordPageReqVO extends PageParam {

    @Schema(description = "学员用户编号（管理端筛选；学员端由后端强制为当前登录用户）", example = "2048")
    private Long userId;

    @Schema(description = "积分类型", example = "daily_login")
    private String type;

}
