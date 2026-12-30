package cn.iocoder.yudao.module.exam.controller.admin.learner.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 学员个人资料 Response VO")
@Data
public class ExamLearnerProfileRespVO {

    @Schema(description = "用户编号", example = "2048")
    private Long userId;

    @Schema(description = "邮箱", example = "kaoyou@lingxi.com")
    private String email;

    @Schema(description = "昵称", example = "考友1024")
    private String nickname;

    @Schema(description = "头像地址", example = "https://www.iocoder.cn/avatar.png")
    private String avatar;

    @Schema(description = "个人简介", example = "软考备考中，每天刷题 30 道")
    private String introduction;

    @Schema(description = "累计总积分", example = "128")
    private Integer totalPoints;

    @Schema(description = "连续签到天数", example = "7")
    private Integer continuousDays;

    @Schema(description = "今天是否已签到领取每日登录积分", example = "true")
    private Boolean signedToday;

}
