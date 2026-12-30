package cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 错题本 Response VO")
@Data
public class ExamWrongQuestionRespVO {

    @Schema(description = "错题编号", example = "1")
    private Long id;

    @Schema(description = "用户编号", example = "1")
    private Long userId;

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "科目名称", example = "软件设计师")
    private String subjectName;

    @Schema(description = "知识点编号", example = "1")
    private Long knowledgePointId;

    @Schema(description = "知识点名称", example = "数据结构")
    private String knowledgePointName;

    @Schema(description = "题目编号", example = "1")
    private Long questionId;

    @Schema(description = "题型", example = "1")
    private Integer questionType;

    @Schema(description = "难度", example = "2")
    private Integer difficulty;

    @Schema(description = "题干")
    private String questionContent;

    @Schema(description = "标准答案")
    private String questionAnswer;

    @Schema(description = "答案解析")
    private String analysis;

    @Schema(description = "答错次数", example = "2")
    private Integer wrongCount;

    @Schema(description = "答对次数", example = "1")
    private Integer correctCount;

    @Schema(description = "最近答错时间")
    private LocalDateTime lastWrongTime;

    @Schema(description = "最近一次错误答案", example = "B")
    private String lastAnswer;

    @Schema(description = "是否已掌握", example = "false")
    private Boolean mastered;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

}
