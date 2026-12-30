package cn.iocoder.yudao.module.exam.controller.admin.point;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.exam.controller.admin.point.vo.ExamPointRecordPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.point.vo.ExamPointRecordRespVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamPointRecordDO;
import cn.iocoder.yudao.module.exam.service.point.ExamPointService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 积分流水")
@RestController
@RequestMapping("/exam/point-record")
@Validated
public class ExamPointRecordController {

    @Resource
    private ExamPointService examPointService;

    @GetMapping("/page")
    @Operation(summary = "获得积分流水分页（管理端，可按 userId、type 筛选，按编号倒序）")
    public CommonResult<PageResult<ExamPointRecordRespVO>> getPointRecordPage(
            @Valid ExamPointRecordPageReqVO reqVO) {
        PageResult<ExamPointRecordDO> pageResult = examPointService.getPointRecordPage(reqVO);
        return success(BeanUtils.toBean(pageResult, ExamPointRecordRespVO.class));
    }

}
