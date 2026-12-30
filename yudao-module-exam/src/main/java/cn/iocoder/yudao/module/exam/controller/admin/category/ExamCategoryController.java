package cn.iocoder.yudao.module.exam.controller.admin.category;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.exam.controller.admin.category.vo.ExamCategoryPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.category.vo.ExamCategoryRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.category.vo.ExamCategorySaveReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.category.vo.ExamCategorySimpleRespVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.category.ExamCategoryDO;
import cn.iocoder.yudao.module.exam.service.category.ExamCategoryService;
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

@Tag(name = "管理后台 - 考试大类")
@RestController
@RequestMapping("/exam/category")
@Validated
public class ExamCategoryController {

    @Resource
    private ExamCategoryService examCategoryService;

    @PostMapping("/create")
    @Operation(summary = "创建考试大类")
    @PreAuthorize("@ss.hasPermission('exam:category:create')")
    public CommonResult<Long> createCategory(@Valid @RequestBody ExamCategorySaveReqVO createReqVO) {
        return success(examCategoryService.createCategory(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新考试大类")
    @PreAuthorize("@ss.hasPermission('exam:category:update')")
    public CommonResult<Boolean> updateCategory(@Valid @RequestBody ExamCategorySaveReqVO updateReqVO) {
        examCategoryService.updateCategory(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除考试大类")
    @Parameter(name = "id", description = "考试大类编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:category:delete')")
    public CommonResult<Boolean> deleteCategory(@RequestParam("id") Long id) {
        examCategoryService.deleteCategory(id);
        return success(true);
    }

    @DeleteMapping("/delete-list")
    @Operation(summary = "批量删除考试大类")
    @Parameter(name = "ids", description = "考试大类编号数组", required = true)
    @PreAuthorize("@ss.hasPermission('exam:category:delete')")
    public CommonResult<Boolean> deleteCategoryList(@RequestParam("ids") List<Long> ids) {
        examCategoryService.deleteCategoryList(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得考试大类")
    @Parameter(name = "id", description = "考试大类编号", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('exam:category:query')")
    public CommonResult<ExamCategoryRespVO> getCategory(@RequestParam("id") Long id) {
        ExamCategoryDO category = examCategoryService.getCategory(id);
        return success(BeanUtils.toBean(category, ExamCategoryRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得考试大类分页")
    @PreAuthorize("@ss.hasPermission('exam:category:query')")
    public CommonResult<PageResult<ExamCategoryRespVO>> getCategoryPage(@Valid ExamCategoryPageReqVO pageReqVO) {
        PageResult<ExamCategoryDO> pageResult = examCategoryService.getCategoryPage(pageReqVO);
        return success(BeanUtils.toBean(pageResult, ExamCategoryRespVO.class));
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获得考试大类精简列表", description = "只包含开启状态的大类，主要用于前端的下拉选项")
    public CommonResult<List<ExamCategorySimpleRespVO>> getCategorySimpleList() {
        List<ExamCategoryDO> list = examCategoryService.getCategorySimpleList();
        return success(BeanUtils.toBean(list, ExamCategorySimpleRespVO.class));
    }

}
