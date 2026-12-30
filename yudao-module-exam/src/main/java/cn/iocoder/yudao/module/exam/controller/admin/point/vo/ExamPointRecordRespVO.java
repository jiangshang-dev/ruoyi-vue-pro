package cn.iocoder.yudao.module.exam.controller.admin.point.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 积分流水 Response VO")
@Data
public class ExamPointRecordRespVO {

    @Schema(description = "流水编号", example = "1024")
    private Long id;

    @Schema(description = "学员用户编号", example = "2048")
    private Long userId;

    @Schema(description = "积分变动值（正数为获得，负数为扣减）", example = "5")
    private Integer changePoints;

    @Schema(description = "变动后积分余额", example = "128")
    private Integer balanceAfter;

    @Schema(description = "积分类型（daily_login/streak_bonus/practice/exam/exam_pass/admin_adjust）", example = "daily_login")
    private String type;

    @Schema(description = "业务编号", example = "daily:2026-12-30")
    private String bizId;

    @Schema(description = "流水标题", example = "每日登录积分")
    private String title;

    @Schema(description = "备注", example = "连续签到第 3 天")
    private String remark;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

}
