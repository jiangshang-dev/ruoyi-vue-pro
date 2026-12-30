package cn.iocoder.yudao.module.exam.service.subject;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectSaveReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.category.ExamCategoryDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.dal.mysql.category.ExamCategoryMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.subject.ExamSubjectMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.*;

/**
 * 考试科目 Service 实现类
 */
@Service
@Validated
public class ExamSubjectServiceImpl implements ExamSubjectService {

    @Resource
    private ExamSubjectMapper subjectMapper;
    @Resource
    private ExamCategoryMapper categoryMapper;
    @Resource
    private ExamQuestionMapper questionMapper;

    @Override
    public Long createSubject(ExamSubjectSaveReqVO createReqVO) {
        // 校验大类存在与编码唯一
        validateCategoryExists(createReqVO.getCategoryId());
        validateCodeUnique(null, createReqVO.getCode());
        // 插入
        ExamSubjectDO subject = BeanUtils.toBean(createReqVO, ExamSubjectDO.class);
        subjectMapper.insert(subject);
        return subject.getId();
    }

    @Override
    public void updateSubject(ExamSubjectSaveReqVO updateReqVO) {
        // 校验存在、大类存在与编码唯一
        validateSubjectExists(updateReqVO.getId());
        validateCategoryExists(updateReqVO.getCategoryId());
        validateCodeUnique(updateReqVO.getId(), updateReqVO.getCode());
        // 只更新表单字段，避免覆盖题目 / 试卷数量等统计字段
        ExamSubjectDO updateObj = new ExamSubjectDO();
        updateObj.setId(updateReqVO.getId());
        updateObj.setCategoryId(updateReqVO.getCategoryId());
        updateObj.setName(updateReqVO.getName());
        updateObj.setCode(updateReqVO.getCode());
        updateObj.setGrade(updateReqVO.getGrade());
        updateObj.setCoverUrl(updateReqVO.getCoverUrl());
        updateObj.setDescription(updateReqVO.getDescription());
        updateObj.setSort(updateReqVO.getSort());
        updateObj.setStatus(updateReqVO.getStatus());
        subjectMapper.updateById(updateObj);
    }

    @Override
    public void deleteSubject(Long id) {
        validateSubjectExists(id);
        // 校验是否被题目使用
        if (questionMapper.selectCount(ExamQuestionDO::getSubjectId, id) > 0) {
            throw exception(SUBJECT_HAS_QUESTION);
        }
        subjectMapper.deleteById(id);
    }

    @Override
    public void deleteSubjectList(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        // 逐个删除，保证业务校验生效
        ids.forEach(this::deleteSubject);
    }

    @Override
    public ExamSubjectDO getSubject(Long id) {
        return subjectMapper.selectById(id);
    }

    @Override
    public List<ExamSubjectDO> getSubjectList(Long categoryId, Integer status) {
        return subjectMapper.selectList(new LambdaQueryWrapperX<ExamSubjectDO>()
                .eqIfPresent(ExamSubjectDO::getCategoryId, categoryId)
                .eqIfPresent(ExamSubjectDO::getStatus, status)
                .orderByAsc(ExamSubjectDO::getSort)
                .orderByAsc(ExamSubjectDO::getId));
    }

    @Override
    public PageResult<ExamSubjectRespVO> getSubjectPage(ExamSubjectPageReqVO pageReqVO) {
        PageResult<ExamSubjectDO> pageResult = subjectMapper.selectPage(pageReqVO,
                new LambdaQueryWrapperX<ExamSubjectDO>()
                        .eqIfPresent(ExamSubjectDO::getCategoryId, pageReqVO.getCategoryId())
                        .likeIfPresent(ExamSubjectDO::getName, pageReqVO.getName())
                        .likeIfPresent(ExamSubjectDO::getCode, pageReqVO.getCode())
                        .eqIfPresent(ExamSubjectDO::getGrade, pageReqVO.getGrade())
                        .eqIfPresent(ExamSubjectDO::getStatus, pageReqVO.getStatus())
                        .orderByAsc(ExamSubjectDO::getSort)
                        .orderByAsc(ExamSubjectDO::getId));
        if (CollUtil.isEmpty(pageResult.getList())) {
            return new PageResult<>(Collections.emptyList(), 0L);
        }
        List<ExamSubjectRespVO> list = BeanUtils.toBean(pageResult.getList(), ExamSubjectRespVO.class);
        // 填充大类名称
        Set<Long> categoryIds = convertSet(list, ExamSubjectRespVO::getCategoryId);
        Map<Long, ExamCategoryDO> categoryMap = CollUtil.isEmpty(categoryIds) ? Collections.emptyMap()
                : convertMap(categoryMapper.selectByIds(categoryIds), ExamCategoryDO::getId);
        list.forEach(item -> {
            ExamCategoryDO category = categoryMap.get(item.getCategoryId());
            if (category != null) {
                item.setCategoryName(category.getName());
            }
        });
        return new PageResult<>(list, pageResult.getTotal());
    }

    @Override
    public List<ExamSubjectDO> getSubjectSimpleList(Long categoryId) {
        return getSubjectList(categoryId, CommonStatusEnum.ENABLE.getStatus());
    }

    private void validateSubjectExists(Long id) {
        if (id == null) {
            return;
        }
        if (subjectMapper.selectById(id) == null) {
            throw exception(SUBJECT_NOT_EXISTS);
        }
    }

    private void validateCategoryExists(Long categoryId) {
        if (categoryMapper.selectById(categoryId) == null) {
            throw exception(CATEGORY_NOT_EXISTS);
        }
    }

    private void validateCodeUnique(Long id, String code) {
        // 编码允许为空，为空时不校验唯一性
        if (StrUtil.isBlank(code)) {
            return;
        }
        ExamSubjectDO subject = subjectMapper.selectByCode(code);
        if (subject == null) {
            return;
        }
        // 如果 id 为空，说明不用比较是否为相同 id 的科目
        if (id == null || !subject.getId().equals(id)) {
            throw exception(SUBJECT_CODE_DUPLICATE);
        }
    }

}
