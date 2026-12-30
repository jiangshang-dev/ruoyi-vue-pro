package cn.iocoder.yudao.module.exam.service.learner;

import cn.iocoder.yudao.module.exam.controller.admin.learner.vo.ExamLearnerProfileRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.learner.vo.ExamLearnerProfileUpdateReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamLearnerProfileDO;
import cn.iocoder.yudao.module.exam.dal.mysql.point.ExamLearnerProfileMapper;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.LEARNER_USER_NOT_EXISTS;

/**
 * 考试学员资料 Service 实现类
 *
 * 昵称 / 头像存储在 system_users，简介 / 积分等扩展信息存储在 exam_learner_profile。
 */
@Service
@Validated
@Slf4j
public class ExamLearnerServiceImpl implements ExamLearnerService {

    @Resource
    private AdminUserMapper examAdminUserMapper;
    @Resource
    private ExamLearnerProfileMapper examLearnerProfileMapper;

    @Override
    public ExamLearnerProfileRespVO getProfile(Long userId) {
        AdminUserDO user = examAdminUserMapper.selectById(userId);
        if (user == null) {
            throw exception(LEARNER_USER_NOT_EXISTS);
        }
        ExamLearnerProfileDO profile = getOrCreateProfile(userId);
        ExamLearnerProfileRespVO respVO = new ExamLearnerProfileRespVO();
        respVO.setUserId(user.getId());
        respVO.setEmail(user.getEmail());
        respVO.setNickname(user.getNickname());
        respVO.setAvatar(user.getAvatar());
        respVO.setIntroduction(profile.getIntroduction());
        respVO.setTotalPoints(profile.getTotalPoints());
        respVO.setContinuousDays(profile.getContinuousDays());
        respVO.setSignedToday(LocalDate.now().equals(profile.getLastRewardDate()));
        return respVO;
    }

    @Override
    public Boolean updateProfile(Long userId, ExamLearnerProfileUpdateReqVO reqVO) {
        // 1. 更新 system_users 的昵称 / 头像（精确更新两列，null 字段不更新）
        if (reqVO.getNickname() != null || reqVO.getAvatar() != null) {
            LambdaUpdateWrapper<AdminUserDO> updateWrapper = new LambdaUpdateWrapper<AdminUserDO>()
                    .eq(AdminUserDO::getId, userId)
                    .set(reqVO.getNickname() != null, AdminUserDO::getNickname, reqVO.getNickname())
                    .set(reqVO.getAvatar() != null, AdminUserDO::getAvatar, reqVO.getAvatar());
            examAdminUserMapper.update(null, updateWrapper);
        }
        // 2. 简介 upsert 到学员档案
        if (reqVO.getIntroduction() != null) {
            ExamLearnerProfileDO profile = getOrCreateProfile(userId);
            ExamLearnerProfileDO updateDO = new ExamLearnerProfileDO();
            updateDO.setId(profile.getId());
            updateDO.setIntroduction(reqVO.getIntroduction());
            examLearnerProfileMapper.updateById(updateDO);
        }
        return Boolean.TRUE;
    }

    /**
     * 获取学员档案，不存在则懒创建（user_id 唯一索引兜底并发）
     */
    private ExamLearnerProfileDO getOrCreateProfile(Long userId) {
        ExamLearnerProfileDO profile = examLearnerProfileMapper.selectByUserId(userId);
        if (profile != null) {
            return profile;
        }
        profile = new ExamLearnerProfileDO();
        profile.setUserId(userId);
        profile.setIntroduction("");
        profile.setTotalPoints(0);
        profile.setContinuousDays(0);
        try {
            examLearnerProfileMapper.insert(profile);
        } catch (DuplicateKeyException e) {
            profile = examLearnerProfileMapper.selectByUserId(userId);
        }
        return profile;
    }

}
