package cn.iocoder.yudao.module.exam.controller.admin.app;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.exam.controller.admin.category.vo.ExamCategorySimpleRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo.ExamKnowledgePointRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectRespVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.category.ExamCategoryDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.knowledge.ExamKnowledgePointDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.service.category.ExamCategoryService;
import cn.iocoder.yudao.module.exam.service.knowledgepoint.ExamKnowledgePointService;
import cn.iocoder.yudao.module.exam.service.paper.ExamPaperService;
import cn.iocoder.yudao.module.exam.service.subject.ExamSubjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 学员端（exams-ui）公开浏览接口
 *
 * 与管理后台接口的区别：
 * 1. 全部接口 {@link PermitAll}，未登录游客也可访问（仅用于首页、题库、科目详情等浏览场景）；
 * 2. 分页/详情强制只返回「开启状态」的已发布数据，避免草稿/停用数据外泄；
 * 3. 刷题动作（开始练习/考试、作答、交卷、错题、收藏、个人资料、积分）仍走原有需要登录的接口。
 */
@Tag(name = "学员端 - 公开浏览")
@RestController
@RequestMapping("/exam/app")
@Validated
public class ExamAppBrowseController {

    @Resource
    private ExamCategoryService examCategoryService;
    @Resource
    private ExamSubjectService examSubjectService;
    @Resource
    private ExamPaperService examPaperService;
    @Resource
    private ExamKnowledgePointService examKnowledgePointService;

    @GetMapping("/category-list")
    @Operation(summary = "获得开放考试大类列表（游客可访问）")
    @PermitAll
    public CommonResult<List<ExamCategorySimpleRespVO>> getCategoryList() {
        List<ExamCategoryDO> list = examCategoryService.getCategorySimpleList();
        return success(BeanUtils.toBean(list, ExamCategorySimpleRespVO.class));
    }

    @GetMapping("/subject-page")
    @Operation(summary = "获得已开启考试科目分页（游客可访问）")
    @PermitAll
    public CommonResult<PageResult<ExamSubjectRespVO>> getSubjectPage(@Valid ExamSubjectPageReqVO pageReqVO) {
        // 强制只查询开启状态，忽略前端传入的 status
        pageReqVO.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return success(examSubjectService.getSubjectPage(pageReqVO));
    }

    @GetMapping("/subject-get")
    @Operation(summary = "获得已开启考试科目详情（游客可访问）")
    @Parameter(name = "id", description = "科目编号", required = true, example = "1")
    @PermitAll
    public CommonResult<ExamSubjectRespVO> getSubject(@RequestParam("id") Long id) {
        ExamSubjectDO subject = examSubjectService.getSubject(id);
        if (subject == null || !CommonStatusEnum.ENABLE.getStatus().equals(subject.getStatus())) {
            return success(null);
        }
        return success(BeanUtils.toBean(subject, ExamSubjectRespVO.class));
    }

    @GetMapping("/paper-page")
    @Operation(summary = "获得已开启试卷分页（游客可访问）")
    @PermitAll
    public CommonResult<PageResult<ExamPaperRespVO>> getPaperPage(@Valid ExamPaperPageReqVO pageReqVO) {
        // 强制只查询开启（已发布）状态的试卷
        pageReqVO.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return success(examPaperService.getPaperPage(pageReqVO));
    }

    @GetMapping("/knowledge-point-list")
    @Operation(summary = "获得科目下已开启知识点精简列表（游客可访问）")
    @Parameter(name = "subjectId", description = "科目编号", example = "1")
    @PermitAll
    public CommonResult<List<ExamKnowledgePointRespVO>> getKnowledgePointList(
            @RequestParam(value = "subjectId", required = false) Long subjectId) {
        List<ExamKnowledgePointDO> list = examKnowledgePointService.getKnowledgePointSimpleList(subjectId);
        return success(BeanUtils.toBean(list, ExamKnowledgePointRespVO.class));
    }

}
