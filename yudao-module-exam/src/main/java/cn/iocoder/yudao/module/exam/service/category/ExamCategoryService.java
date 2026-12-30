package cn.iocoder.yudao.module.exam.service.category;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.category.vo.ExamCategoryPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.category.vo.ExamCategorySaveReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.category.ExamCategoryDO;

import java.util.List;

/**
 * 考试大类 Service 接口
 */
public interface ExamCategoryService {

    /**
     * 创建考试大类
     *
     * @param createReqVO 创建信息
     * @return 考试大类编号
     */
    Long createCategory(ExamCategorySaveReqVO createReqVO);

    /**
     * 更新考试大类
     *
     * @param updateReqVO 更新信息
     */
    void updateCategory(ExamCategorySaveReqVO updateReqVO);

    /**
     * 删除考试大类
     *
     * @param id 考试大类编号
     */
    void deleteCategory(Long id);

    /**
     * 批量删除考试大类
     *
     * @param ids 考试大类编号数组
     */
    void deleteCategoryList(List<Long> ids);

    /**
     * 获得考试大类
     *
     * @param id 考试大类编号
     * @return 考试大类
     */
    ExamCategoryDO getCategory(Long id);

    /**
     * 按状态获得考试大类列表
     *
     * @param status 状态，为空时查询全部
     * @return 考试大类列表
     */
    List<ExamCategoryDO> getCategoryListByStatus(Integer status);

    /**
     * 获得考试大类分页
     *
     * @param pageReqVO 分页查询
     * @return 考试大类分页
     */
    PageResult<ExamCategoryDO> getCategoryPage(ExamCategoryPageReqVO pageReqVO);

    /**
     * 获得开启状态的考试大类列表，用于下拉选项
     *
     * @return 考试大类列表
     */
    List<ExamCategoryDO> getCategorySimpleList();

}
