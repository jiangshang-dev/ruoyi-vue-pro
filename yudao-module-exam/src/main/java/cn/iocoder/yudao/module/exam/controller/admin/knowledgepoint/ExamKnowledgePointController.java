package cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo.ExamKnowledgePointPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo.ExamKnowledgePointRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo.ExamKnowledgePointSaveReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.knowledge.ExamKnowledgePointDO;
import cn.iocoder.yudao.module.exam.service.knowledgepoint.ExamKnowledgePointService;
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

@Tag(name = "管理后台 - 知识点")
@RestController
@RequestMapping("/exam/knowledge-point")
@Validated
public class ExamKnowledgePointController {

    @Resource
    private ExamKnowledgePointService examKnowledgePointService;

    @PostMapping("/create")
    @Operation(summary = "创建知识点")
    @PreAuthorize("@ss.hasPermission('exam:knowledge-point:create')")
    public CommonResult<Long> createKnowledgePoint(@Valid @RequestBody ExamKnowledgePointSaveReqVO createReqVO) {
        return success(examKnowledgePointService.createKnowledgePoint(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新知识点")
    @PreAuthorize("@ss.hasPermission('exam:knowledge-point:update')")
    public CommonResult<Boolean> updateKnowledgePoint(@Valid @RequestBody ExamKnowledgePointSaveReqVO updateReqVO) {
        examKnowledgePointService.updateKnowledgePoint(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除知识点")
    @Parameter(name = "id", description = "知识点编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:knowledge-point:delete')")
    public CommonResult<Boolean> deleteKnowledgePoint(@RequestParam("id") Long id) {
        examKnowledgePointService.deleteKnowledgePoint(id);
        return success(true);
    }

    @DeleteMapping("/delete-list")
    @Operation(summary = "批量删除知识点")
    @Parameter(name = "ids", description = "知识点编号数组", required = true)
    @PreAuthorize("@ss.hasPermission('exam:knowledge-point:delete')")
    public CommonResult<Boolean> deleteKnowledgePointList(@RequestParam("ids") List<Long> ids) {
        examKnowledgePointService.deleteKnowledgePointList(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得知识点")
    @Parameter(name = "id", description = "知识点编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:knowledge-point:query')")
    public CommonResult<ExamKnowledgePointRespVO> getKnowledgePoint(@RequestParam("id") Long id) {
        ExamKnowledgePointDO knowledgePoint = examKnowledgePointService.getKnowledgePoint(id);
        return success(BeanUtils.toBean(knowledgePoint, ExamKnowledgePointRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得知识点分页")
    @PreAuthorize("@ss.hasPermission('exam:knowledge-point:query')")
    public CommonResult<PageResult<ExamKnowledgePointRespVO>> getKnowledgePointPage(
            @Valid ExamKnowledgePointPageReqVO pageReqVO) {
        return success(examKnowledgePointService.getKnowledgePointPage(pageReqVO));
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获得知识点精简列表", description = "只包含开启状态的知识点，主要用于前端的下拉选项")
    @Parameter(name = "subjectId", description = "科目编号", example = "1")
    public CommonResult<List<ExamKnowledgePointRespVO>> getKnowledgePointSimpleList(
            @RequestParam(value = "subjectId", required = false) Long subjectId) {
        List<ExamKnowledgePointDO> list = examKnowledgePointService.getKnowledgePointSimpleList(subjectId);
        return success(BeanUtils.toBean(list, ExamKnowledgePointRespVO.class));
    }

}
