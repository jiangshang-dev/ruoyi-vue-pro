package cn.iocoder.yudao.module.exam.dal.mysql.subject;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ExamSubjectMapper extends BaseMapperX<ExamSubjectDO> {

    /**
     * 按大类查询科目列表，按 sort 升序、id 升序
     *
     * @param categoryId 考试大类编号
     * @return 科目列表
     */
    default List<ExamSubjectDO> selectListByCategoryId(Long categoryId) {
        return selectList(new LambdaQueryWrapperX<ExamSubjectDO>()
                .eq(ExamSubjectDO::getCategoryId, categoryId)
                .orderByAsc(ExamSubjectDO::getSort)
                .orderByAsc(ExamSubjectDO::getId));
    }

    /**
     * 按状态查询科目列表，按 sort 升序、id 升序
     *
     * @param status 状态，为空时查询全部
     * @return 科目列表
     */
    default List<ExamSubjectDO> selectListByStatus(Integer status) {
        return selectList(new LambdaQueryWrapperX<ExamSubjectDO>()
                .eqIfPresent(ExamSubjectDO::getStatus, status)
                .orderByAsc(ExamSubjectDO::getSort)
                .orderByAsc(ExamSubjectDO::getId));
    }

    /**
     * 按科目编码查询考试科目
     *
     * @param code 科目编码
     * @return 考试科目
     */
    default ExamSubjectDO selectByCode(String code) {
        return selectOne(ExamSubjectDO::getCode, code);
    }

}
