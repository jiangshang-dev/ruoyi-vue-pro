package cn.iocoder.yudao.module.exam.controller.admin.subject;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectSaveReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectSimpleRespVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.service.subject.ExamSubjectService;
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

@Tag(name = "管理后台 - 考试科目")
@RestController
@RequestMapping("/exam/subject")
@Validated
public class ExamSubjectController {

    @Resource
    private ExamSubjectService examSubjectService;

    @PostMapping("/create")
    @Operation(summary = "创建考试科目")
    @PreAuthorize("@ss.hasPermission('exam:subject:create')")
    public CommonResult<Long> createSubject(@Valid @RequestBody ExamSubjectSaveReqVO createReqVO) {
        return success(examSubjectService.createSubject(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新考试科目")
    @PreAuthorize("@ss.hasPermission('exam:subject:update')")
    public CommonResult<Boolean> updateSubject(@Valid @RequestBody ExamSubjectSaveReqVO updateReqVO) {
        examSubjectService.updateSubject(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除考试科目")
    @Parameter(name = "id", description = "科目编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:subject:delete')")
    public CommonResult<Boolean> deleteSubject(@RequestParam("id") Long id) {
        examSubjectService.deleteSubject(id);
        return success(true);
    }

    @DeleteMapping("/delete-list")
    @Operation(summary = "批量删除考试科目")
    @Parameter(name = "ids", description = "科目编号数组", required = true)
    @PreAuthorize("@ss.hasPermission('exam:subject:delete')")
    public CommonResult<Boolean> deleteSubjectList(@RequestParam("ids") List<Long> ids) {
        examSubjectService.deleteSubjectList(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得考试科目")
    @Parameter(name = "id", description = "科目编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:subject:query')")
    public CommonResult<ExamSubjectRespVO> getSubject(@RequestParam("id") Long id) {
        ExamSubjectDO subject = examSubjectService.getSubject(id);
        return success(BeanUtils.toBean(subject, ExamSubjectRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得考试科目分页")
    @PreAuthorize("@ss.hasPermission('exam:subject:query')")
    public CommonResult<PageResult<ExamSubjectRespVO>> getSubjectPage(@Valid ExamSubjectPageReqVO pageReqVO) {
        return success(examSubjectService.getSubjectPage(pageReqVO));
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获得考试科目精简列表", description = "只包含开启状态的科目，主要用于前端的下拉选项")
    @Parameter(name = "categoryId", description = "考试大类编号", example = "1")
    public CommonResult<List<ExamSubjectSimpleRespVO>> getSubjectSimpleList(
            @RequestParam(value = "categoryId", required = false) Long categoryId) {
        List<ExamSubjectDO> list = examSubjectService.getSubjectSimpleList(categoryId);
        return success(BeanUtils.toBean(list, ExamSubjectSimpleRespVO.class));
    }

}
