package cn.iocoder.yudao.module.exam.dal.mysql.paper;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.controller.admin.paper.vo.ExamPaperPageReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.paper.ExamPaperDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ExamPaperMapper extends BaseMapperX<ExamPaperDO> {

    /**
     * 按科目 + 状态查询试卷列表，按 sort 升序、id 降序
     *
     * @param subjectId 科目编号
     * @param status    状态，为空时查询全部
     * @return 试卷列表
     */
    default List<ExamPaperDO> selectListBySubjectId(Long subjectId, Integer status) {
        return selectList(new LambdaQueryWrapperX<ExamPaperDO>()
                .eq(ExamPaperDO::getSubjectId, subjectId)
                .eqIfPresent(ExamPaperDO::getStatus, status)
                .orderByAsc(ExamPaperDO::getSort)
                .orderByDesc(ExamPaperDO::getId));
    }

    /**
     * 按条件分页查询试卷，按 id 降序
     *
     * @param reqVO 分页查询条件
     * @return 试卷分页
     */
    default PageResult<ExamPaperDO> selectPage(ExamPaperPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<ExamPaperDO>()
                .eqIfPresent(ExamPaperDO::getSubjectId, reqVO.getSubjectId())
                .eqIfPresent(ExamPaperDO::getCategoryId, reqVO.getCategoryId())
                .likeIfPresent(ExamPaperDO::getName, reqVO.getName())
                .eqIfPresent(ExamPaperDO::getType, reqVO.getType())
                .eqIfPresent(ExamPaperDO::getYear, reqVO.getYear())
                .eqIfPresent(ExamPaperDO::getDifficulty, reqVO.getDifficulty())
                .eqIfPresent(ExamPaperDO::getStatus, reqVO.getStatus())
                .betweenIfPresent(ExamPaperDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(ExamPaperDO::getId));
    }

}
