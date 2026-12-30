package cn.iocoder.yudao.module.exam.dal.mysql.point;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.point.ExamPointRecordDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 考试积分流水 Mapper
 */
@Mapper
public interface ExamPointRecordMapper extends BaseMapperX<ExamPointRecordDO> {

    /**
     * 按 用户 + 积分类型 + 业务编号 查询流水，用于发放幂等判断
     *
     * @param userId 学员用户编号
     * @param type   积分类型
     * @param bizId  业务编号
     * @return 积分流水
     */
    default ExamPointRecordDO selectByUserTypeBiz(Long userId, String type, String bizId) {
        return selectOne(ExamPointRecordDO::getUserId, userId,
                ExamPointRecordDO::getType, type,
                ExamPointRecordDO::getBizId, bizId);
    }

}
