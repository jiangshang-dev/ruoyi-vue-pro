package cn.iocoder.yudao.module.exam.service.knowledgepoint;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo.ExamKnowledgePointPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo.ExamKnowledgePointRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo.ExamKnowledgePointSaveReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.knowledge.ExamKnowledgePointDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.dal.mysql.knowledge.ExamKnowledgePointMapper;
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
 * 知识点 Service 实现类
 */
@Service
@Validated
public class ExamKnowledgePointServiceImpl implements ExamKnowledgePointService {

    @Resource
    private ExamKnowledgePointMapper knowledgePointMapper;
    @Resource
    private ExamSubjectMapper subjectMapper;
    @Resource
    private ExamQuestionMapper questionMapper;

    @Override
    public Long createKnowledgePoint(ExamKnowledgePointSaveReqVO createReqVO) {
        // 校验科目、父节点、名称唯一
        Long parentId = createReqVO.getParentId() == null ? 0L : createReqVO.getParentId();
        validateSubjectExists(createReqVO.getSubjectId());
        ExamKnowledgePointDO parent = validateParent(null, parentId);
        validateNameUnique(null, createReqVO.getSubjectId(), parentId, createReqVO.getName());
        // 插入，自动计算层级与祖先链路
        ExamKnowledgePointDO knowledgePoint = BeanUtils.toBean(createReqVO, ExamKnowledgePointDO.class);
        knowledgePoint.setParentId(parentId);
        knowledgePoint.setDepth(buildDepth(parent));
        knowledgePoint.setPath(buildPath(parent));
        knowledgePointMapper.insert(knowledgePoint);
        return knowledgePoint.getId();
    }

    @Override
    public void updateKnowledgePoint(ExamKnowledgePointSaveReqVO updateReqVO) {
        // 校验存在、科目、父节点、名称唯一
        validateKnowledgePointExists(updateReqVO.getId());
        Long parentId = updateReqVO.getParentId() == null ? 0L : updateReqVO.getParentId();
        validateSubjectExists(updateReqVO.getSubjectId());
        ExamKnowledgePointDO parent = validateParent(updateReqVO.getId(), parentId);
        validateNameUnique(updateReqVO.getId(), updateReqVO.getSubjectId(), parentId, updateReqVO.getName());
        // 只更新表单字段，避免覆盖题目数量等统计字段
        ExamKnowledgePointDO updateObj = new ExamKnowledgePointDO();
        updateObj.setId(updateReqVO.getId());
        updateObj.setSubjectId(updateReqVO.getSubjectId());
        updateObj.setParentId(parentId);
        updateObj.setName(updateReqVO.getName());
        updateObj.setCode(updateReqVO.getCode());
        updateObj.setDepth(buildDepth(parent));
        updateObj.setPath(buildPath(parent));
        updateObj.setDescription(updateReqVO.getDescription());
        updateObj.setSort(updateReqVO.getSort());
        updateObj.setStatus(updateReqVO.getStatus());
        knowledgePointMapper.updateById(updateObj);
    }

    @Override
    public void deleteKnowledgePoint(Long id) {
        validateKnowledgePointExists(id);
        // 校验是否存在子知识点
        if (knowledgePointMapper.selectCount(ExamKnowledgePointDO::getParentId, id) > 0) {
            throw exception(KNOWLEDGE_POINT_EXISTS_CHILDREN);
        }
        // 校验是否被题目使用
        if (questionMapper.selectCount(ExamQuestionDO::getKnowledgePointId, id) > 0) {
            throw exception(KNOWLEDGE_POINT_HAS_QUESTION);
        }
        knowledgePointMapper.deleteById(id);
    }

    @Override
    public void deleteKnowledgePointList(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        // 逐个删除，保证业务校验生效
        ids.forEach(this::deleteKnowledgePoint);
    }

    @Override
    public ExamKnowledgePointDO getKnowledgePoint(Long id) {
        return knowledgePointMapper.selectById(id);
    }

    @Override
    public List<ExamKnowledgePointDO> getKnowledgePointList(Long subjectId, Integer status) {
        return knowledgePointMapper.selectList(new LambdaQueryWrapperX<ExamKnowledgePointDO>()
                .eqIfPresent(ExamKnowledgePointDO::getSubjectId, subjectId)
                .eqIfPresent(ExamKnowledgePointDO::getStatus, status)
                .orderByAsc(ExamKnowledgePointDO::getSort)
                .orderByAsc(ExamKnowledgePointDO::getId));
    }

    @Override
    public PageResult<ExamKnowledgePointRespVO> getKnowledgePointPage(ExamKnowledgePointPageReqVO pageReqVO) {
        PageResult<ExamKnowledgePointDO> pageResult = knowledgePointMapper.selectPage(pageReqVO,
                new LambdaQueryWrapperX<ExamKnowledgePointDO>()
                        .eqIfPresent(ExamKnowledgePointDO::getSubjectId, pageReqVO.getSubjectId())
                        .eqIfPresent(ExamKnowledgePointDO::getParentId, pageReqVO.getParentId())
                        .likeIfPresent(ExamKnowledgePointDO::getName, pageReqVO.getName())
                        .eqIfPresent(ExamKnowledgePointDO::getStatus, pageReqVO.getStatus())
                        .orderByAsc(ExamKnowledgePointDO::getSort)
                        .orderByAsc(ExamKnowledgePointDO::getId));
        if (CollUtil.isEmpty(pageResult.getList())) {
            return new PageResult<>(Collections.emptyList(), 0L);
        }
        List<ExamKnowledgePointRespVO> list = BeanUtils.toBean(pageResult.getList(),
                ExamKnowledgePointRespVO.class);
        // 填充科目名称
        Set<Long> subjectIds = convertSet(list, ExamKnowledgePointRespVO::getSubjectId);
        Map<Long, ExamSubjectDO> subjectMap = CollUtil.isEmpty(subjectIds) ? Collections.emptyMap()
                : convertMap(subjectMapper.selectByIds(subjectIds), ExamSubjectDO::getId);
        // 填充父知识点名称
        Set<Long> parentIds = convertSet(list, ExamKnowledgePointRespVO::getParentId,
                item -> item.getParentId() != null && item.getParentId() > 0);
        Map<Long, ExamKnowledgePointDO> parentMap = CollUtil.isEmpty(parentIds) ? Collections.emptyMap()
                : convertMap(knowledgePointMapper.selectByIds(parentIds), ExamKnowledgePointDO::getId);
        list.forEach(item -> {
            ExamSubjectDO subject = subjectMap.get(item.getSubjectId());
            if (subject != null) {
                item.setSubjectName(subject.getName());
            }
            ExamKnowledgePointDO parent = parentMap.get(item.getParentId());
            if (parent != null) {
                item.setParentName(parent.getName());
            }
        });
        return new PageResult<>(list, pageResult.getTotal());
    }

    @Override
    public List<ExamKnowledgePointDO> getKnowledgePointSimpleList(Long subjectId) {
        return getKnowledgePointList(subjectId, CommonStatusEnum.ENABLE.getStatus());
    }

    private void validateKnowledgePointExists(Long id) {
        if (knowledgePointMapper.selectById(id) == null) {
            throw exception(KNOWLEDGE_POINT_NOT_EXISTS);
        }
    }

    private void validateSubjectExists(Long subjectId) {
        if (subjectMapper.selectById(subjectId) == null) {
            throw exception(SUBJECT_NOT_EXISTS);
        }
    }

    /**
     * 校验父知识点：必须存在，且不能是自己
     *
     * @return 父知识点，parentId 为 0 时返回 null
     */
    private ExamKnowledgePointDO validateParent(Long id, Long parentId) {
        if (parentId == null || parentId <= 0) {
            return null;
        }
        if (parentId.equals(id)) {
            throw exception(KNOWLEDGE_POINT_PARENT_ERROR);
        }
        ExamKnowledgePointDO parent = knowledgePointMapper.selectById(parentId);
        if (parent == null) {
            throw exception(KNOWLEDGE_POINT_PARENT_NOT_EXISTS);
        }
        return parent;
    }

    private void validateNameUnique(Long id, Long subjectId, Long parentId, String name) {
        ExamKnowledgePointDO knowledgePoint = knowledgePointMapper
                .selectBySubjectIdAndParentIdAndName(subjectId, parentId, name);
        if (knowledgePoint == null) {
            return;
        }
        // 如果 id 为空，说明不用比较是否为相同 id 的知识点
        if (id == null || !knowledgePoint.getId().equals(id)) {
            throw exception(KNOWLEDGE_POINT_NAME_DUPLICATE);
        }
    }

    /**
     * 层级深度：一级节点为 1，子节点为父节点深度 + 1
     */
    private Integer buildDepth(ExamKnowledgePointDO parent) {
        if (parent == null) {
            return 1;
        }
        return parent.getDepth() == null ? 2 : parent.getDepth() + 1;
    }

    /**
     * 祖先链路：一级节点为空字符串，子节点为「父节点祖先链 + 父节点编号」
     */
    private String buildPath(ExamKnowledgePointDO parent) {
        if (parent == null) {
            return "";
        }
        return StrUtil.isBlank(parent.getPath()) ? String.valueOf(parent.getId())
                : parent.getPath() + "," + parent.getId();
    }

}
