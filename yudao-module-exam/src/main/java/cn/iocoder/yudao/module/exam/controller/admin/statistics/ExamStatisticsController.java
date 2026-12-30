package cn.iocoder.yudao.module.exam.controller.admin.statistics;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamQuestionTypeStatRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamSubjectQuestionStatRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.statistics.vo.ExamTrendRespVO;
import cn.iocoder.yudao.module.exam.service.statistics.ExamStatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 考试数据看板")
@RestController
@RequestMapping("/exam/statistics")
@Validated
public class ExamStatisticsController {

    @Resource
    private ExamStatisticsService examStatisticsService;

    @GetMapping("/overview")
    @Operation(summary = "获得看板总览统计")
    public CommonResult<ExamStatisticsOverviewRespVO> getOverview() {
        return success(examStatisticsService.getOverview());
    }

    @GetMapping("/question-type")
    @Operation(summary = "获得题目类型分布")
    public CommonResult<List<ExamQuestionTypeStatRespVO>> getQuestionTypeStatistics() {
        return success(examStatisticsService.getQuestionTypeStatistics());
    }

    @GetMapping("/subject-question")
    @Operation(summary = "获得科目题量分布（前 15）")
    public CommonResult<List<ExamSubjectQuestionStatRespVO>> getSubjectQuestionStatistics() {
        return success(examStatisticsService.getSubjectQuestionStatistics());
    }

    @GetMapping("/trend")
    @Operation(summary = "获得近 N 天趋势（days 只允许 7 或 30，其他按 7 处理）")
    @Parameter(name = "days", description = "天数：7 或 30", example = "7")
    public CommonResult<List<ExamTrendRespVO>> getTrend(
            @RequestParam(value = "days", required = false) Integer days) {
        return success(examStatisticsService.getTrend(days));
    }

}
