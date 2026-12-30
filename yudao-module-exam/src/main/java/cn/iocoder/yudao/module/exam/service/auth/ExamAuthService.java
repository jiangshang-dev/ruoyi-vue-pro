package cn.iocoder.yudao.module.exam.service.auth;

import cn.iocoder.yudao.module.system.controller.admin.auth.vo.AuthLoginRespVO;

/**
 * 刷题邮箱认证 Service 接口
 *
 * 供学员端（H5 / 小程序 / 前端三端）使用，接口在 Security 配置中放行，无需登录 Token。
 */
public interface ExamAuthService {

    /**
     * 发送邮箱登录验证码（6 位数字，10 分钟有效，60 秒重发锁）
     *
     * @param email 邮箱
     * @return 是否发送成功
     */
    Boolean sendEmailCode(String email);

    /**
     * 邮箱验证码登录：校验验证码 → 查询/自动创建用户 → 发放每日登录积分 → 创建 OAuth2 Token
     *
     * @param email 邮箱
     * @param code  验证码
     * @return 登录响应（userId / accessToken / refreshToken / expiresTime）
     */
    AuthLoginRespVO emailLogin(String email, String code);

}
