package cn.iocoder.yudao.module.exam.controller.admin.review;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.review.vo.ExamReviewBatchReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.review.vo.ExamReviewPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.review.vo.ExamReviewReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.review.vo.ExamReviewRespVO;
import cn.iocoder.yudao.module.exam.service.record.ExamRecordService;
import cn.iocoder.yudao.module.exam.service.review.ExamReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 阅卷中心")
@RestController
@RequestMapping("/exam/review")
@Validated
public class ExamReviewController {

    @Resource
    private ExamReviewService examReviewService;
    @Resource
    private ExamRecordService examRecordService;

    @GetMapping("/page")
    @Operation(summary = "获得阅卷分页", description = "默认查询主观题；可按阅卷状态筛选待阅卷")
    @PreAuthorize("@ss.hasPermission('exam:review:query')")
    public CommonResult<PageResult<ExamReviewRespVO>> getReviewPage(@Valid ExamReviewPageReqVO pageReqVO) {
        return success(examReviewService.getReviewPage(pageReqVO));
    }

    @GetMapping("/list-by-record")
    @Operation(summary = "获得指定作答记录的阅卷明细")
    @Parameter(name = "recordId", description = "作答记录编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:review:query')")
    public CommonResult<List<ExamReviewRespVO>> getReviewListByRecord(@RequestParam("recordId") Long recordId) {
        return success(examReviewService.getReviewListByRecordId(recordId));
    }

    @PutMapping("/submit")
    @Operation(summary = "单题阅卷打分")
    @PreAuthorize("@ss.hasPermission('exam:review:submit')")
    public CommonResult<Boolean> reviewAnswer(@Valid @RequestBody ExamReviewReqVO reviewReqVO) {
        examReviewService.reviewAnswer(reviewReqVO);
        return success(true);
    }

    @PutMapping("/submit-batch")
    @Operation(summary = "批量阅卷打分")
    @PreAuthorize("@ss.hasPermission('exam:review:submit')")
    public CommonResult<Boolean> reviewAnswerBatch(@Valid @RequestBody ExamReviewBatchReqVO batchReqVO) {
        examReviewService.reviewAnswerBatch(batchReqVO);
        return success(true);
    }

    @PutMapping("/auto")
    @Operation(summary = "重新执行关键词自动评分", description = "按得分点关键词对主观题重新自动评分，并重置为待阅卷")
    @Parameter(name = "answerId", description = "答题编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:review:auto')")
    public CommonResult<Boolean> autoScore(@RequestParam("answerId") Long answerId) {
        examRecordService.autoScoreAnswer(answerId);
        return success(true);
    }

}
