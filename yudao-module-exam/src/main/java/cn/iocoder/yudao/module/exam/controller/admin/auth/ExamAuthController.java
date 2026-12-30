package cn.iocoder.yudao.module.exam.controller.admin.auth;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.exam.controller.admin.auth.vo.ExamEmailCodeReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.auth.vo.ExamEmailLoginReqVO;
import cn.iocoder.yudao.module.exam.service.auth.ExamAuthService;
import cn.iocoder.yudao.module.system.controller.admin.auth.vo.AuthLoginRespVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 刷题邮箱认证")
@RestController
@RequestMapping("/exam/auth")
@Validated
public class ExamAuthController {

    @Resource
    private ExamAuthService examAuthService;

    @PostMapping("/email-code")
    @Operation(summary = "发送邮箱登录验证码（6 位数字，10 分钟有效，60 秒重发限制）")
    @PermitAll
    public CommonResult<Boolean> sendEmailCode(@Valid @RequestBody ExamEmailCodeReqVO reqVO) {
        return success(examAuthService.sendEmailCode(reqVO.getEmail()));
    }

    @PostMapping("/email-login")
    @Operation(summary = "邮箱验证码登录（用户不存在时自动创建学员账号并发放每日登录积分）")
    @PermitAll
    public CommonResult<AuthLoginRespVO> emailLogin(@Valid @RequestBody ExamEmailLoginReqVO reqVO) {
        return success(examAuthService.emailLogin(reqVO.getEmail(), reqVO.getCode()));
    }

}
