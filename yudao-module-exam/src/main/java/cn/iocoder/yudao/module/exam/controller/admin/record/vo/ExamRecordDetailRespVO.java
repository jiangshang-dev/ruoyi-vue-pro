package cn.iocoder.yudao.module.exam.controller.admin.record.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - 作答详情 Response VO")
@Data
public class ExamRecordDetailRespVO {

    @Schema(description = "作答记录")
    private ExamRecordRespVO record;

    @Schema(description = "答题明细列表")
    private List<ExamAnswerRespVO> answers;

    @Schema(description = "是否展示答案与解析", example = "true")
    private Boolean showAnswer;

}
