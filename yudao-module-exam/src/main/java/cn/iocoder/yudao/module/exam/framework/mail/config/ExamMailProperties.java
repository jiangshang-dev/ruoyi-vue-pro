package cn.iocoder.yudao.module.exam.framework.mail.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 刷题考试模块邮箱配置
 *
 * 对应 application-local.yaml 中 exam.mail 前缀。
 * enable=false 或 host 为空时，验证码只打印在后端日志，便于本地联调。
 */
@Component
@ConfigurationProperties(prefix = "exam.mail")
@Data
public class ExamMailProperties {

    /**
     * 是否真实发送邮件
     */
    private Boolean enable = false;
    /**
     * SMTP 服务器地址，例如 smtp.qq.com
     */
    private String host;
    /**
     * SMTP 端口，SSL 一般为 465
     */
    private Integer port = 465;
    /**
     * 是否开启 SSL
     */
    private Boolean ssl = true;
    /**
     * 发件邮箱账号
     */
    private String username;
    /**
     * 邮箱 SMTP 授权码（不是登录密码）
     */
    private String password;
    /**
     * 发件人，例如：灵犀刷题 <your@qq.com>
     */
    private String from;

}
