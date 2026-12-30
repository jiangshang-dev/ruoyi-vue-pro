package cn.iocoder.yudao.module.exam.controller.admin.question.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Schema(description = "管理后台 - 题目选项创建/修改 Request VO")
@Data
public class ExamQuestionOptionSaveVO {

    @Schema(description = "选项编号", example = "1")
    private Long id;

    @Schema(description = "选项标识", requiredMode = Schema.RequiredMode.REQUIRED, example = "A")
    @NotBlank(message = "选项标识不能为空")
    private String optionKey;

    @Schema(description = "选项内容（富文本 HTML）", example = "<p>浏览器/服务器架构</p>")
    private String content;

    @Schema(description = "是否为正确选项", example = "true")
    private Boolean isCorrect;

    @Schema(description = "显示顺序", example = "1")
    private Integer sort;

    @Schema(description = "选项级解析", example = "B/S 架构属于浏览器/服务器架构")
    private String analysis;

}
