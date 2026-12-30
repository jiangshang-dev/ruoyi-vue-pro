package cn.iocoder.yudao.module.exam.controller.admin.wrongquestion;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo.ExamWrongQuestionPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo.ExamWrongQuestionRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo.ExamWrongQuestionUpdateReqVO;
import cn.iocoder.yudao.module.exam.service.wrongquestion.ExamWrongQuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 错题本")
@RestController
@RequestMapping("/exam/wrong-question")
@Validated
public class ExamWrongQuestionController {

    @Resource
    private ExamWrongQuestionService examWrongQuestionService;

    @GetMapping("/page")
    @Operation(summary = "获得我的错题分页")
    public CommonResult<PageResult<ExamWrongQuestionRespVO>> getWrongQuestionPage(
            @Valid ExamWrongQuestionPageReqVO pageReqVO) {
        return success(examWrongQuestionService.getWrongQuestionPage(pageReqVO));
    }

    @GetMapping("/unmastered-count")
    @Operation(summary = "获得未掌握的错题数量")
    @Parameter(name = "subjectId", description = "科目编号，为空表示全部", example = "1")
    public CommonResult<Long> getUnmasteredCount(@RequestParam(value = "subjectId", required = false) Long subjectId) {
        return success(examWrongQuestionService.getUnmasteredCount(subjectId));
    }

    @PutMapping("/update")
    @Operation(summary = "更新错题", description = "标记已掌握 / 填写备注")
    public CommonResult<Boolean> updateWrongQuestion(@Valid @RequestBody ExamWrongQuestionUpdateReqVO updateReqVO) {
        examWrongQuestionService.updateWrongQuestion(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除错题")
    @Parameter(name = "id", description = "错题编号", required = true, example = "1")
    public CommonResult<Boolean> deleteWrongQuestion(@RequestParam("id") Long id) {
        examWrongQuestionService.deleteWrongQuestion(id);
        return success(true);
    }

    @DeleteMapping("/delete-list")
    @Operation(summary = "批量删除错题")
    @Parameter(name = "ids", description = "错题编号数组", required = true)
    public CommonResult<Boolean> deleteWrongQuestionList(@RequestParam("ids") List<Long> ids) {
        examWrongQuestionService.deleteWrongQuestionList(ids);
        return success(true);
    }

}
