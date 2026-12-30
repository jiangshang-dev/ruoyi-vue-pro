package cn.iocoder.yudao.module.exam.controller.admin.point.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 积分配置 Response VO")
@Data
public class ExamPointConfigRespVO {

    @Schema(description = "配置编号，固定为 1", example = "1")
    private Long id;

    @Schema(description = "是否开启积分体系", example = "true")
    private Boolean enabled;

    @Schema(description = "每日登录积分", example = "5")
    private Integer dailyLoginPoints;

    @Schema(description = "连续签到奖励周期（天）", example = "7")
    private Integer streakCycleDays;

    @Schema(description = "连签满一个周期额外奖励积分", example = "20")
    private Integer streak7BonusPoints;

    @Schema(description = "练习时每作答一题获得的积分", example = "2")
    private Integer practiceQuestionPoints;

    @Schema(description = "练习时每答对一题额外获得的积分", example = "3")
    private Integer practiceCorrectPoints;

    @Schema(description = "考试交卷参与积分", example = "10")
    private Integer examSubmitPoints;

    @Schema(description = "考试达到及格分额外奖励积分", example = "30")
    private Integer examPassBonusPoints;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

}
