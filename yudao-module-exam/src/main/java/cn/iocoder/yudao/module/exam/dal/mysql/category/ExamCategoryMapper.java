package cn.iocoder.yudao.module.exam.dal.mysql.category;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.dal.dataobject.category.ExamCategoryDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ExamCategoryMapper extends BaseMapperX<ExamCategoryDO> {

    /**
     * 按状态查询考试大类列表，按 sort 升序、id 升序
     *
     * @param status 状态，为空时查询全部
     * @return 考试大类列表
     */
    default List<ExamCategoryDO> selectListByStatus(Integer status) {
        return selectList(new LambdaQueryWrapperX<ExamCategoryDO>()
                .eqIfPresent(ExamCategoryDO::getStatus, status)
                .orderByAsc(ExamCategoryDO::getSort)
                .orderByAsc(ExamCategoryDO::getId));
    }

    /**
     * 按大类编码查询考试大类
     *
     * @param code 大类编码
     * @return 考试大类
     */
    default ExamCategoryDO selectByCode(String code) {
        return selectOne(ExamCategoryDO::getCode, code);
    }

}
