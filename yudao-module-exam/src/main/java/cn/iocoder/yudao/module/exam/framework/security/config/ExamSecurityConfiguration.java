package cn.iocoder.yudao.module.exam.framework.security.config;

import cn.iocoder.yudao.framework.security.config.AuthorizeRequestsCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

/**
 * Exam 模块的 Security 配置
 *
 * 1. 邮箱验证码发送 / 邮箱验证码登录为学员端公开接口，无需登录 Token；
 * 2. /exam/app/** 为学员端游客浏览接口（首页、题库、科目详情、试卷与知识点浏览），同样放行；
 *    刷题动作（开始练习/考试、作答、交卷、错题、收藏、个人资料、积分）不在放行范围内。
 */
@Configuration(proxyBeanMethods = false, value = "examSecurityConfiguration")
public class ExamSecurityConfiguration {

    @Bean("examAuthorizeRequestsCustomizer")
    public AuthorizeRequestsCustomizer authorizeRequestsCustomizer() {
        return new AuthorizeRequestsCustomizer() {

            @Override
            public void customize(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry registry) {
                // 邮箱验证码认证（框架会自动补充 /admin-api 前缀）
                registry.requestMatchers(buildAdminApi("/exam/auth/**")).permitAll();
                // 学员端游客只读浏览接口
                registry.requestMatchers(buildAdminApi("/exam/app/**")).permitAll();
            }

        };
    }

}
