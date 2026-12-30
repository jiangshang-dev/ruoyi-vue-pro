package cn.iocoder.yudao.module.exam.controller.admin.paper;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperSaveReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperSimpleRespVO;
import cn.iocoder.yudao.module.exam.service.paper.ExamPaperService;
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

@Tag(name = "管理后台 - 试卷")
@RestController
@RequestMapping("/exam/paper")
@Validated
public class ExamPaperController {

    @Resource
    private ExamPaperService examPaperService;

    @PostMapping("/create")
    @Operation(summary = "创建试卷")
    @PreAuthorize("@ss.hasPermission('exam:paper:create')")
    public CommonResult<Long> createPaper(@Valid @RequestBody ExamPaperSaveReqVO createReqVO) {
        return success(examPaperService.createPaper(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "修改试卷")
    @PreAuthorize("@ss.hasPermission('exam:paper:update')")
    public CommonResult<Boolean> updatePaper(@Valid @RequestBody ExamPaperSaveReqVO updateReqVO) {
        examPaperService.updatePaper(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除试卷")
    @Parameter(name = "id", description = "试卷编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:paper:delete')")
    public CommonResult<Boolean> deletePaper(@RequestParam("id") Long id) {
        examPaperService.deletePaper(id);
        return success(true);
    }

    @DeleteMapping("/delete-list")
    @Operation(summary = "批量删除试卷")
    @Parameter(name = "ids", description = "试卷编号数组", required = true)
    @PreAuthorize("@ss.hasPermission('exam:paper:delete')")
    public CommonResult<Boolean> deletePaperList(@RequestParam("ids") List<Long> ids) {
        examPaperService.deletePaperList(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得试卷详情")
    @Parameter(name = "id", description = "试卷编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:paper:query')")
    public CommonResult<ExamPaperRespVO> getPaper(@RequestParam("id") Long id) {
        return success(examPaperService.getPaper(id));
    }

    @GetMapping("/page")
    @Operation(summary = "获得试卷分页列表")
    @PreAuthorize("@ss.hasPermission('exam:paper:query')")
    public CommonResult<PageResult<ExamPaperRespVO>> getPaperPage(@Valid ExamPaperPageReqVO pageReqVO) {
        return success(examPaperService.getPaperPage(pageReqVO));
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获得试卷精简列表", description = "只包含已开启的试卷，主要用于前端的下拉选项")
    @Parameter(name = "subjectId", description = "科目编号，为空表示全部", example = "1")
    @PreAuthorize("@ss.hasPermission('exam:paper:query')")
    public CommonResult<List<ExamPaperSimpleRespVO>> getSimplePaperList(
            @RequestParam(value = "subjectId", required = false) Long subjectId) {
        return success(examPaperService.getSimplePaperList(subjectId));
    }

    @PutMapping("/publish")
    @Operation(summary = "发布试卷")
    @Parameter(name = "id", description = "试卷编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:paper:publish')")
    public CommonResult<Boolean> publishPaper(@RequestParam("id") Long id) {
        examPaperService.publishPaper(id);
        return success(true);
    }

}
