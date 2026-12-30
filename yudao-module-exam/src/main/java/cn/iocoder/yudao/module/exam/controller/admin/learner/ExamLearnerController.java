package cn.iocoder.yudao.module.exam.controller.admin.learner;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.exam.controller.admin.learner.vo.ExamLearnerProfileRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.learner.vo.ExamLearnerProfileUpdateReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.point.vo.ExamPointRecordPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.point.vo.ExamPointRecordRespVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamPointRecordDO;
import cn.iocoder.yudao.module.exam.service.learner.ExamLearnerService;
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

@Tag(name = "管理后台 - 学员资料与我的积分")
@RestController
@RequestMapping("/exam/learner")
@Validated
public class ExamLearnerController {

    @Resource
    private ExamLearnerService examLearnerService;
    @Resource
    private ExamPointService examPointService;

    @GetMapping("/profile")
    @Operation(summary = "获得当前登录学员的个人资料（含积分、连签、今日签到状态）")
    public CommonResult<ExamLearnerProfileRespVO> getProfile() {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        return success(examLearnerService.getProfile(userId));
    }

    @PutMapping("/profile")
    @Operation(summary = "修改当前登录学员的个人资料（仅更新非 null 字段）")
    public CommonResult<Boolean> updateProfile(@Valid @RequestBody ExamLearnerProfileUpdateReqVO reqVO) {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        return success(examLearnerService.updateProfile(userId, reqVO));
    }

    @GetMapping("/point-page")
    @Operation(summary = "获得当前登录学员的积分流水分页（按编号倒序）")
    public CommonResult<PageResult<ExamPointRecordRespVO>> getPointRecordPage(@Valid ExamPointRecordPageReqVO reqVO) {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        // 强制只能查询本人流水，忽略前端传入的 userId
        reqVO.setUserId(userId);
        PageResult<ExamPointRecordDO> pageResult = examPointService.getPointRecordPage(reqVO);
        return success(BeanUtils.toBean(pageResult, ExamPointRecordRespVO.class));
    }

}
