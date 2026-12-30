package cn.iocoder.yudao.module.exam.controller.admin.favorite.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 题目收藏 Response VO")
@Data
public class ExamQuestionFavoriteRespVO {

    @Schema(description = "收藏编号", example = "1")
    private Long id;

    @Schema(description = "用户编号", example = "1")
    private Long userId;

    @Schema(description = "科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "科目名称", example = "软件设计师")
    private String subjectName;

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

    @Schema(description = "收藏时间")
    private LocalDateTime createTime;

}
