package cn.iocoder.yudao.module.exam.service.category;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.controller.admin.category.vo.ExamCategoryPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.category.vo.ExamCategorySaveReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.category.ExamCategoryDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.knowledge.ExamKnowledgePointDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.dal.mysql.category.ExamCategoryMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.knowledge.ExamKnowledgePointMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.subject.ExamSubjectMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.*;

/**
 * 考试大类 Service 实现类
 */
@Service
@Validated
public class ExamCategoryServiceImpl implements ExamCategoryService {

    @Resource
    private ExamCategoryMapper categoryMapper;
    @Resource
    private ExamSubjectMapper subjectMapper;
    @Resource
    private ExamKnowledgePointMapper knowledgePointMapper;

    @Override
    public Long createCategory(ExamCategorySaveReqVO createReqVO) {
        // 校验编码唯一
        validateCodeUnique(null, createReqVO.getCode());
        // 插入
        ExamCategoryDO category = BeanUtils.toBean(createReqVO, ExamCategoryDO.class);
        categoryMapper.insert(category);
        return category.getId();
    }

    @Override
    public void updateCategory(ExamCategorySaveReqVO updateReqVO) {
        // 校验存在与编码唯一
        validateCategoryExists(updateReqVO.getId());
        validateCodeUnique(updateReqVO.getId(), updateReqVO.getCode());
        // 只更新表单字段，避免覆盖其它字段
        ExamCategoryDO updateObj = new ExamCategoryDO();
        updateObj.setId(updateReqVO.getId());
        updateObj.setName(updateReqVO.getName());
        updateObj.setCode(updateReqVO.getCode());
        updateObj.setIcon(updateReqVO.getIcon());
        updateObj.setDescription(updateReqVO.getDescription());
        updateObj.setSort(updateReqVO.getSort());
        updateObj.setStatus(updateReqVO.getStatus());
        categoryMapper.updateById(updateObj);
    }

    @Override
    public void deleteCategory(Long id) {
        validateCategoryExists(id);
        List<ExamSubjectDO> subjects = subjectMapper.selectListByCategoryId(id);
        List<Long> subjectIds = convertList(subjects, ExamSubjectDO::getId);
        // 校验是否被知识点使用（知识点挂在科目下），优先提示更深层的原因
        if (CollUtil.isNotEmpty(subjectIds)
                && knowledgePointMapper.selectCount(new LambdaQueryWrapperX<ExamKnowledgePointDO>()
                .in(ExamKnowledgePointDO::getSubjectId, subjectIds)) > 0) {
            throw exception(CATEGORY_HAS_KNOWLEDGE_POINT);
        }
        // 校验是否被科目使用
        if (CollUtil.isNotEmpty(subjects)) {
            throw exception(CATEGORY_HAS_SUBJECT);
        }
        categoryMapper.deleteById(id);
    }

    @Override
    public void deleteCategoryList(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        // 逐个删除，保证业务校验生效
        ids.forEach(this::deleteCategory);
    }

    @Override
    public ExamCategoryDO getCategory(Long id) {
        return categoryMapper.selectById(id);
    }

    @Override
    public List<ExamCategoryDO> getCategoryListByStatus(Integer status) {
        return categoryMapper.selectListByStatus(status);
    }

    @Override
    public PageResult<ExamCategoryDO> getCategoryPage(ExamCategoryPageReqVO pageReqVO) {
        return categoryMapper.selectPage(pageReqVO, new LambdaQueryWrapperX<ExamCategoryDO>()
                .likeIfPresent(ExamCategoryDO::getName, pageReqVO.getName())
                .likeIfPresent(ExamCategoryDO::getCode, pageReqVO.getCode())
                .eqIfPresent(ExamCategoryDO::getStatus, pageReqVO.getStatus())
                .orderByAsc(ExamCategoryDO::getSort)
                .orderByAsc(ExamCategoryDO::getId));
    }

    @Override
    public List<ExamCategoryDO> getCategorySimpleList() {
        return categoryMapper.selectListByStatus(CommonStatusEnum.ENABLE.getStatus());
    }

    private void validateCategoryExists(Long id) {
        if (id == null) {
            return;
        }
        if (categoryMapper.selectById(id) == null) {
            throw exception(CATEGORY_NOT_EXISTS);
        }
    }

    private void validateCodeUnique(Long id, String code) {
        ExamCategoryDO category = categoryMapper.selectByCode(code);
        if (category == null) {
            return;
        }
        // 如果 id 为空，说明不用比较是否为相同 id 的大类
        if (id == null || !category.getId().equals(id)) {
            throw exception(CATEGORY_CODE_DUPLICATE);
        }
    }

}
