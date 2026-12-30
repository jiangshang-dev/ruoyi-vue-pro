package cn.iocoder.yudao.module.exam.controller.admin.point.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - 积分配置保存 Request VO（id 固定为 1，存在则更新）")
@Data
public class ExamPointConfigSaveReqVO {

    @Schema(description = "配置编号，固定为 1", example = "1")
    private Long id;

    @Schema(description = "是否开启积分体系", requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
    @NotNull(message = "是否开启积分体系不能为空")
    private Boolean enabled;

    @Schema(description = "每日登录积分", requiredMode = Schema.RequiredMode.REQUIRED, example = "5")
    @NotNull(message = "每日登录积分不能为空")
    private Integer dailyLoginPoints;

    @Schema(description = "连续签到奖励周期（天）", requiredMode = Schema.RequiredMode.REQUIRED, example = "7")
    @NotNull(message = "连签周期天数不能为空")
    private Integer streakCycleDays;

    @Schema(description = "连签满一个周期额外奖励积分", requiredMode = Schema.RequiredMode.REQUIRED, example = "20")
    @NotNull(message = "连签周期奖励积分不能为空")
    private Integer streak7BonusPoints;

    @Schema(description = "练习时每作答一题获得的积分", requiredMode = Schema.RequiredMode.REQUIRED, example = "2")
    @NotNull(message = "练习单题积分不能为空")
    private Integer practiceQuestionPoints;

    @Schema(description = "练习时每答对一题额外获得的积分", requiredMode = Schema.RequiredMode.REQUIRED, example = "3")
    @NotNull(message = "练习答对奖励积分不能为空")
    private Integer practiceCorrectPoints;

    @Schema(description = "考试交卷参与积分", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    @NotNull(message = "考试交卷积分不能为空")
    private Integer examSubmitPoints;

    @Schema(description = "考试达到及格分额外奖励积分", requiredMode = Schema.RequiredMode.REQUIRED, example = "30")
    @NotNull(message = "考试通过奖励积分不能为空")
    private Integer examPassBonusPoints;

}
