package cn.iocoder.yudao.module.exam.service.learner;

import cn.iocoder.yudao.module.exam.controller.admin.learner.vo.ExamLearnerProfileRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.learner.vo.ExamLearnerProfileUpdateReqVO;

/**
 * 考试学员资料 Service 接口
 */
public interface ExamLearnerService {

    /**
     * 获取当前登录学员的资料（档案行不存在时懒创建）
     *
     * @param userId 学员用户编号
     * @return 学员资料
     */
    ExamLearnerProfileRespVO getProfile(Long userId);

    /**
     * 修改当前登录学员的资料，仅更新非 null 字段
     *
     * @param userId 学员用户编号
     * @param reqVO  资料修改
     * @return 是否成功
     */
    Boolean updateProfile(Long userId, ExamLearnerProfileUpdateReqVO reqVO);

}
