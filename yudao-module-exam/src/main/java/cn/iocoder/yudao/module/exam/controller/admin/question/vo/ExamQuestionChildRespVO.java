package cn.iocoder.yudao.module.exam.controller.admin.question.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "管理后台 - 案例小问 Response VO")
@Data
public class ExamQuestionChildRespVO {

    @Schema(description = "小问编号", example = "2")
    private Long id;

    @Schema(description = "小问题干（富文本 HTML）", example = "<p>请说明该架构的优点。</p>")
    private String content;

    @Schema(description = "参考答案")
    private String answer;

    @Schema(description = "答案解析（富文本 HTML）")
    private String analysis;

    @Schema(description = "建议分值", example = "5.00")
    private BigDecimal score;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "选项列表")
    private List<ExamQuestionOptionSaveVO> options;

    @Schema(description = "得分点列表")
    private List<ExamQuestionPointSaveVO> points;

}
