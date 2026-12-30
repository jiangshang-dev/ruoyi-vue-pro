package cn.iocoder.yudao.module.exam.dal.mysql.knowledge;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.knowledge.ExamKnowledgePointDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ExamKnowledgePointMapper extends BaseMapperX<ExamKnowledgePointDO> {

    /**
     * 按科目查询知识点列表，按 sort 升序、id 升序
     *
     * @param subjectId 科目编号
     * @return 知识点列表
     */
    default List<ExamKnowledgePointDO> selectListBySubjectId(Long subjectId) {
        return selectList(new LambdaQueryWrapperX<ExamKnowledgePointDO>()
                .eq(ExamKnowledgePointDO::getSubjectId, subjectId)
                .orderByAsc(ExamKnowledgePointDO::getSort)
                .orderByAsc(ExamKnowledgePointDO::getId));
    }

    /**
     * 按父知识点查询子知识点列表，按 sort 升序、id 升序
     *
     * @param parentId 父知识点编号，0 表示一级知识点
     * @return 知识点列表
     */
    default List<ExamKnowledgePointDO> selectListByParentId(Long parentId) {
        return selectList(new LambdaQueryWrapperX<ExamKnowledgePointDO>()
                .eq(ExamKnowledgePointDO::getParentId, parentId)
                .orderByAsc(ExamKnowledgePointDO::getSort)
                .orderByAsc(ExamKnowledgePointDO::getId));
    }

    /**
     * 按科目 + 父节点 + 名称查询知识点（用于校验同父节点下名称唯一）
     *
     * @param subjectId 科目编号
     * @param parentId  父知识点编号，0 表示一级知识点
     * @param name      知识点名称
     * @return 知识点
     */
    default ExamKnowledgePointDO selectBySubjectIdAndParentIdAndName(Long subjectId, Long parentId, String name) {
        return selectOne(new LambdaQueryWrapperX<ExamKnowledgePointDO>()
                .eq(ExamKnowledgePointDO::getSubjectId, subjectId)
                .eq(ExamKnowledgePointDO::getParentId, parentId)
                .eq(ExamKnowledgePointDO::getName, name));
    }

}
