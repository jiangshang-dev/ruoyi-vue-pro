package cn.iocoder.yudao.module.exam.dal.mysql.question;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Mapper
public interface ExamQuestionMapper extends BaseMapperX<ExamQuestionDO> {

    /**
     * 按科目 + 状态查询题目列表，按 sort 升序、id 升序
     *
     * @param subjectId 科目编号
     * @param status    状态，为空时查询全部
     * @return 题目列表
     */
    default List<ExamQuestionDO> selectListBySubjectId(Long subjectId, Integer status) {
        return selectList(new LambdaQueryWrapperX<ExamQuestionDO>()
                .eq(ExamQuestionDO::getSubjectId, subjectId)
                .eqIfPresent(ExamQuestionDO::getStatus, status)
                .orderByAsc(ExamQuestionDO::getSort)
                .orderByAsc(ExamQuestionDO::getId));
    }

    /**
     * 按父题目查询子题目列表（案例小问），按 sort 升序、id 升序
     *
     * @param parentId 父题目编号，0 表示独立题目
     * @return 题目列表
     */
    default List<ExamQuestionDO> selectListByParentId(Long parentId) {
        return selectList(new LambdaQueryWrapperX<ExamQuestionDO>()
                .eq(ExamQuestionDO::getParentId, parentId)
                .orderByAsc(ExamQuestionDO::getSort)
                .orderByAsc(ExamQuestionDO::getId));
    }

    /**
     * 按编号集合查询题目列表
     *
     * @param ids 题目编号集合
     * @return 题目列表
     */
    default List<ExamQuestionDO> selectListByIds(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return selectByIds(ids);
    }

}
