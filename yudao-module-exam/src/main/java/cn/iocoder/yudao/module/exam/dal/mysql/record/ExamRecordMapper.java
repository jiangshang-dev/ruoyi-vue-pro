package cn.iocoder.yudao.module.exam.dal.mysql.record;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.controller.admin.record.vo.ExamRecordPageReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.record.ExamRecordDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ExamRecordMapper extends BaseMapperX<ExamRecordDO> {

    /**
     * 分页查询作答记录，按 id 倒序
     *
     * @param reqVO 分页查询条件
     * @return 作答记录分页
     */
    default PageResult<ExamRecordDO> selectPage(ExamRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<ExamRecordDO>()
                .eqIfPresent(ExamRecordDO::getType, reqVO.getType())
                .eqIfPresent(ExamRecordDO::getSubjectId, reqVO.getSubjectId())
                .eqIfPresent(ExamRecordDO::getPaperId, reqVO.getPaperId())
                .eqIfPresent(ExamRecordDO::getUserId, reqVO.getUserId())
                .eqIfPresent(ExamRecordDO::getStatus, reqVO.getStatus())
                .eqIfPresent(ExamRecordDO::getReviewStatus, reqVO.getReviewStatus())
                .eqIfPresent(ExamRecordDO::getPassed, reqVO.getPassed())
                .betweenIfPresent(ExamRecordDO::getSubmitTime, reqVO.getSubmitTime())
                .betweenIfPresent(ExamRecordDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(ExamRecordDO::getId));
    }

    /**
     * 按用户查询作答记录列表，按 id 倒序
     *
     * @param userId 用户编号
     * @return 作答记录列表
     */
    default List<ExamRecordDO> selectListByUserId(Long userId) {
        return selectList(new LambdaQueryWrapperX<ExamRecordDO>()
                .eq(ExamRecordDO::getUserId, userId)
                .orderByDesc(ExamRecordDO::getId));
    }

    /**
     * 按用户 + 科目查询作答记录列表，按 id 倒序
     *
     * @param userId    用户编号
     * @param subjectId 科目编号
     * @return 作答记录列表
     */
    default List<ExamRecordDO> selectListByUserIdAndSubjectId(Long userId, Long subjectId) {
        return selectList(new LambdaQueryWrapperX<ExamRecordDO>()
                .eq(ExamRecordDO::getUserId, userId)
                .eq(ExamRecordDO::getSubjectId, subjectId)
                .orderByDesc(ExamRecordDO::getId));
    }

}
