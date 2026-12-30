package cn.iocoder.yudao.module.exam.dal.mysql.point;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamLearnerProfileDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 考试学员档案 Mapper
 */
@Mapper
public interface ExamLearnerProfileMapper extends BaseMapperX<ExamLearnerProfileDO> {

    /**
     * 按学员用户编号查询档案
     *
     * @param userId 学员用户编号
     * @return 学员档案
     */
    default ExamLearnerProfileDO selectByUserId(Long userId) {
        return selectOne(ExamLearnerProfileDO::getUserId, userId);
    }

}
