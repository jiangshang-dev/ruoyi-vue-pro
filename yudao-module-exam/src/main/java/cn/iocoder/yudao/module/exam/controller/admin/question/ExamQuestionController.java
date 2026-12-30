package cn.iocoder.yudao.module.exam.controller.admin.question;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionOptionSaveVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionPointSaveVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionSaveReqVO;
import cn.iocoder.yudao.module.exam.service.question.ExamQuestionService;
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

@Tag(name = "管理后台 - 题目")
@RestController
@RequestMapping("/exam/question")
@Validated
public class ExamQuestionController {

    @Resource
    private ExamQuestionService examQuestionService;

    @PostMapping("/create")
    @Operation(summary = "创建题目", description = "支持同时提交选项、得分点、案例小问")
    @PreAuthorize("@ss.hasPermission('exam:question:create')")
    public CommonResult<Long> createQuestion(@Valid @RequestBody ExamQuestionSaveReqVO createReqVO) {
        return success(examQuestionService.createQuestion(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "修改题目", description = "选项、得分点、案例小问按提交内容整体覆盖")
    @PreAuthorize("@ss.hasPermission('exam:question:update')")
    public CommonResult<Boolean> updateQuestion(@Valid @RequestBody ExamQuestionSaveReqVO updateReqVO) {
        examQuestionService.updateQuestion(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除题目", description = "案例材料题会级联删除其小问")
    @Parameter(name = "id", description = "题目编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:question:delete')")
    public CommonResult<Boolean> deleteQuestion(@RequestParam("id") Long id) {
        examQuestionService.deleteQuestion(id);
        return success(true);
    }

    @DeleteMapping("/delete-list")
    @Operation(summary = "批量删除题目")
    @Parameter(name = "ids", description = "题目编号数组", required = true)
    @PreAuthorize("@ss.hasPermission('exam:question:delete')")
    public CommonResult<Boolean> deleteQuestionList(@RequestParam("ids") List<Long> ids) {
        examQuestionService.deleteQuestionList(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得题目详情", description = "含选项、得分点、案例小问")
    @Parameter(name = "id", description = "题目编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:question:query')")
    public CommonResult<ExamQuestionRespVO> getQuestion(@RequestParam("id") Long id) {
        return success(examQuestionService.getQuestion(id));
    }

    @GetMapping("/page")
    @Operation(summary = "获得题目分页")
    @PreAuthorize("@ss.hasPermission('exam:question:query')")
    public CommonResult<PageResult<ExamQuestionRespVO>> getQuestionPage(@Valid ExamQuestionPageReqVO pageReqVO) {
        return success(examQuestionService.getQuestionPage(pageReqVO));
    }

    @GetMapping("/option-list")
    @Operation(summary = "获得题目的选项列表")
    @Parameter(name = "questionId", description = "题目编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:question:query')")
    public CommonResult<List<ExamQuestionOptionSaveVO>> getOptionList(@RequestParam("questionId") Long questionId) {
        return success(examQuestionService.getOptionList(questionId));
    }

    @GetMapping("/point-list")
    @Operation(summary = "获得题目的得分点列表")
    @Parameter(name = "questionId", description = "题目编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:question:query')")
    public CommonResult<List<ExamQuestionPointSaveVO>> getPointList(@RequestParam("questionId") Long questionId) {
        return success(examQuestionService.getPointList(questionId));
    }

}
