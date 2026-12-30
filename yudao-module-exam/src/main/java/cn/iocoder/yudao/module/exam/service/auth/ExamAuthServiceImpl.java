package cn.iocoder.yudao.module.exam.service.auth;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.exam.framework.mail.config.ExamMailProperties;
import cn.iocoder.yudao.module.exam.service.point.ExamPointService;
import cn.iocoder.yudao.module.system.controller.admin.auth.vo.AuthLoginRespVO;
import cn.iocoder.yudao.module.system.dal.dataobject.oauth2.OAuth2AccessTokenDO;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import cn.iocoder.yudao.module.system.enums.oauth2.OAuth2ClientConstants;
import cn.iocoder.yudao.module.system.service.oauth2.OAuth2TokenService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.dromara.hutool.extra.mail.MailAccount;
import org.dromara.hutool.extra.mail.MailUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.AUTH_EMAIL_CODE_ERROR;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.AUTH_EMAIL_CODE_SEND_TOO_FREQUENT;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.AUTH_EMAIL_SEND_FAIL;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.AUTH_USER_CREATE_FAIL;

/**
 * 刷题邮箱认证 Service 实现类
 *
 * 验证码存储在 Redis：
 * 1. exam:email:code:{email}：6 位数字验证码，10 分钟过期；
 * 2. exam:email:code:lock:{email}：60 秒重发锁。
 *
 * 学员统一落在默认租户（编号 1），复用 system_users 与后台 Token 体系。
 */
@Service
@Validated
@Slf4j
public class ExamAuthServiceImpl implements ExamAuthService {

    /**
     * 默认租户编号（芋道默认租户 id = 1）
     */
    private static final Long TENANT_ID_DEFAULT = 1L;
    /**
     * 验证码 Redis key 前缀
     */
    private static final String CODE_KEY_PREFIX = "exam:email:code:";
    /**
     * 重发锁 Redis key 前缀
     */
    private static final String LOCK_KEY_PREFIX = "exam:email:code:lock:";
    /**
     * 验证码有效期：10 分钟
     */
    private static final Duration CODE_EXPIRE = Duration.ofMinutes(10);
    /**
     * 重发间隔：60 秒
     */
    private static final Duration LOCK_EXPIRE = Duration.ofSeconds(60);

    private static final String USERNAME_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Resource(name = "stringRedisTemplate")
    private StringRedisTemplate examStringRedisTemplate;
    @Resource
    private ExamMailProperties examMailProperties;
    @Resource
    private AdminUserMapper examAdminUserMapper;
    @Resource
    private OAuth2TokenService examOAuth2TokenService;
    @Resource
    private ExamPointService examPointService;

    @Override
    public Boolean sendEmailCode(String email) {
        // 1. 60 秒重发锁（setIfAbsent 原子加锁）
        String lockKey = LOCK_KEY_PREFIX + email;
        Boolean acquired = examStringRedisTemplate.opsForValue().setIfAbsent(lockKey, "1", LOCK_EXPIRE);
        if (!Boolean.TRUE.equals(acquired)) {
            throw exception(AUTH_EMAIL_CODE_SEND_TOO_FREQUENT);
        }
        // 2. 生成 6 位数字验证码并写入 Redis（10 分钟）
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        examStringRedisTemplate.opsForValue().set(CODE_KEY_PREFIX + email, code, CODE_EXPIRE);
        // 3. 发送邮件；未配置 SMTP 时仅打印日志兜底联调
        if (Boolean.TRUE.equals(examMailProperties.getEnable())
                && examMailProperties.getHost() != null && !examMailProperties.getHost().isBlank()) {
            try {
                MailAccount mailAccount = new MailAccount()
                        .setHost(examMailProperties.getHost())
                        .setPort(examMailProperties.getPort())
                        .setAuth(true)
                        .setUser(examMailProperties.getUsername())
                        .setPass(examMailProperties.getPassword() == null
                                ? new char[0] : examMailProperties.getPassword().toCharArray())
                        .setFrom(examMailProperties.getFrom())
                        .setSslEnable(examMailProperties.getSsl());
                String content = "<div style=\"font-size:14px;color:#333;\">"
                        + "<p>你好，</p>"
                        + "<p>你正在登录「灵犀刷题」，本次邮箱验证码为：</p>"
                        + "<p style=\"font-size:24px;font-weight:bold;letter-spacing:4px;color:#409eff;\">"
                        + code + "</p>"
                        + "<p>验证码 10 分钟内有效，请勿泄露给他人。如非本人操作，请忽略此邮件。</p>"
                        + "</div>";
                MailUtil.send(mailAccount, email, "【灵犀刷题】登录验证码", content, true);
            } catch (Exception e) {
                log.error("[sendEmailCode][email({}) 邮件发送失败]", email, e);
                // 发送失败释放重发锁，允许用户立即重试
                examStringRedisTemplate.delete(lockKey);
                throw exception(AUTH_EMAIL_SEND_FAIL);
            }
        } else {
            log.warn("[sendEmailCode][exam.mail.enable=false 或 host 未配置，邮箱({}) 登录验证码为：{}，10 分钟内有效]",
                    email, code);
        }
        return Boolean.TRUE;
    }

    @Override
    public AuthLoginRespVO emailLogin(String email, String code) {
        // 1. 校验验证码
        String codeKey = CODE_KEY_PREFIX + email;
        String cachedCode = examStringRedisTemplate.opsForValue().get(codeKey);
        if (cachedCode == null || !cachedCode.equals(code)) {
            throw exception(AUTH_EMAIL_CODE_ERROR);
        }
        // 校验通过立即删除，保证一次性使用
        examStringRedisTemplate.delete(codeKey);
        // 2. 整个用户查询 / 创建 / 发积分 / 发 Token 过程固定在默认租户下执行
        return TenantUtils.execute(TENANT_ID_DEFAULT, () -> {
            AdminUserDO user = examAdminUserMapper.selectByEmail(email);
            if (user == null) {
                user = createUserByEmail(email);
            }
            // 3. 每日登录 / 连签积分（内部按天幂等；积分异常不阻断登录）
            try {
                examPointService.grantDailyLogin(user.getId(), LocalDate.now());
            } catch (Exception e) {
                log.error("[emailLogin][userId({}) 发放每日登录积分失败]", user.getId(), e);
            }
            // 4. 创建 OAuth2 Token（与后台管理端共用 default 客户端）
            OAuth2AccessTokenDO accessTokenDO = examOAuth2TokenService.createAccessToken(
                    user.getId(), UserTypeEnum.ADMIN.getValue(),
                    OAuth2ClientConstants.CLIENT_ID_DEFAULT, null);
            return BeanUtils.toBean(accessTokenDO, AuthLoginRespVO.class);
        });
    }

    /**
     * 邮箱不存在时自动创建学员账号
     *
     * @param email 邮箱
     * @return 新用户
     */
    private AdminUserDO createUserByEmail(String email) {
        AdminUserDO user = new AdminUserDO();
        user.setEmail(email);
        user.setUsername(generateUniqueUsername());
        // 随机 BCrypt 密码：学员走邮箱验证码登录，不使用密码
        user.setPassword(new BCryptPasswordEncoder().encode(UUID.randomUUID().toString()));
        user.setNickname("考友" + String.format("%04d", RANDOM.nextInt(10_000)));
        user.setAvatar(""); // 前端有本地兜底头像
        user.setStatus(CommonStatusEnum.ENABLE.getStatus());
        user.setTenantId(TENANT_ID_DEFAULT);
        examAdminUserMapper.insert(user);
        if (user.getId() == null) {
            throw exception(AUTH_USER_CREATE_FAIL);
        }
        return user;
    }

    /**
     * 生成唯一用户名：u_ + 8 位随机小写字母数字，查重重试 3 次
     */
    private String generateUniqueUsername() {
        for (int attempt = 0; attempt < 3; attempt++) {
            StringBuilder username = new StringBuilder("u_");
            for (int i = 0; i < 8; i++) {
                username.append(USERNAME_CHARS.charAt(RANDOM.nextInt(USERNAME_CHARS.length())));
            }
            String candidate = username.toString();
            if (examAdminUserMapper.selectByUsername(candidate) == null) {
                return candidate;
            }
        }
        throw exception(AUTH_USER_CREATE_FAIL);
    }

}
