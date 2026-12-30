package cn.iocoder.yudao.module.exam.controller.admin.point;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.exam.controller.admin.point.vo.ExamPointConfigRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.point.vo.ExamPointConfigSaveReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamPointConfigDO;
import cn.iocoder.yudao.module.exam.service.point.ExamPointService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 积分配置")
@RestController
@RequestMapping("/exam/point-config")
@Validated
public class ExamPointConfigController {

    @Resource
    private ExamPointService examPointService;

    @GetMapping("/get")
    @Operation(summary = "获得积分配置（id 固定为 1，不存在时返回默认值）")
    public CommonResult<ExamPointConfigRespVO> getConfig() {
        ExamPointConfigDO config = examPointService.getConfig();
        return success(BeanUtils.toBean(config, ExamPointConfigRespVO.class));
    }

    @PutMapping("/update")
    @Operation(summary = "保存积分配置（id 固定为 1，存在则更新）")
    public CommonResult<Boolean> updateConfig(@Valid @RequestBody ExamPointConfigSaveReqVO reqVO) {
        examPointService.saveConfig(reqVO);
        return success(true);
    }

}
