package cn.iocoder.yudao.module.exam.dal.mysql.paper;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.paper.ExamPaperQuestionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

@Mapper
public interface ExamPaperQuestionMapper extends BaseMapperX<ExamPaperQuestionDO> {

    /**
     * 按试卷编号查询试卷题目列表，按 sort 升序、id 升序
     *
     * @param paperId 试卷编号
     * @return 试卷题目列表
     */
    default List<ExamPaperQuestionDO> selectListByPaperId(Long paperId) {
        return selectList(new LambdaQueryWrapperX<ExamPaperQuestionDO>()
                .eq(ExamPaperQuestionDO::getPaperId, paperId)
                .orderByAsc(ExamPaperQuestionDO::getSort)
                .orderByAsc(ExamPaperQuestionDO::getId));
    }

    /**
     * 按试卷编号删除试卷题目
     *
     * @param paperId 试卷编号
     * @return 删除条数
     */
    default int deleteByPaperId(Long paperId) {
        return delete(new LambdaQueryWrapperX<ExamPaperQuestionDO>()
                .eq(ExamPaperQuestionDO::getPaperId, paperId));
    }

    /**
     * 按试卷编号集合批量删除试卷题目
     *
     * @param paperIds 试卷编号集合
     * @return 删除条数
     */
    default int deleteByPaperIds(Collection<Long> paperIds) {
        if (CollUtil.isEmpty(paperIds)) {
            return 0;
        }
        return delete(new LambdaQueryWrapperX<ExamPaperQuestionDO>()
                .in(ExamPaperQuestionDO::getPaperId, paperIds));
    }

}
