package cn.iocoder.yudao.module.exam.service.question;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionChildRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionOptionSaveVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionPointSaveVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionSaveReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionOptionDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.question.ExamQuestionPointDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.knowledge.ExamKnowledgePointDO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;
import cn.iocoder.yudao.module.exam.dal.mysql.knowledge.ExamKnowledgePointMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionOptionMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.question.ExamQuestionPointMapper;
import cn.iocoder.yudao.module.exam.dal.mysql.subject.ExamSubjectMapper;
import cn.iocoder.yudao.module.exam.enums.ExamQuestionTypeEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
import static cn.iocoder.yudao.module.exam.enums.ErrorCodeConstants.*;

/**
 * 题目 Service 实现类
 */
@Service
@Validated
public class ExamQuestionServiceImpl implements ExamQuestionService {

    /**
     * 根题目（独立题目）的父编号
     */
    private static final Long ROOT_PARENT_ID = 0L;

    @Resource
    private ExamQuestionMapper questionMapper;
    @Resource
    private ExamQuestionOptionMapper questionOptionMapper;
    @Resource
    private ExamQuestionPointMapper questionPointMapper;
    @Resource
    private ExamSubjectMapper subjectMapper;
    @Resource
    private ExamKnowledgePointMapper knowledgePointMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createQuestion(ExamQuestionSaveReqVO createReqVO) {
        // 1. 校验题目
        validateQuestionSave(createReqVO);
        // 2. 插入题目；父题目由后端维护，独立题目固定为 0
        ExamQuestionDO question = buildQuestionDO(createReqVO);
        question.setId(null);
        question.setParentId(ROOT_PARENT_ID);
        questionMapper.insert(question);
        // 3. 插入选项、得分点
        insertOptions(question.getId(), createReqVO.getOptions());
        insertPoints(question.getId(), createReqVO.getPoints());
        // 4. 插入案例小问
        insertChildren(question, createReqVO.getChildren());
        // 5. 刷新科目、知识点的题目数量
        refreshStatCount(question.getSubjectId(), createReqVO.getKnowledgePointId());
        return question.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateQuestion(ExamQuestionSaveReqVO updateReqVO) {
        // 1. 校验题目存在，以及题目字段合法
        ExamQuestionDO question = validateQuestionExists(updateReqVO.getId());
        validateQuestionSave(updateReqVO);
        // 2. 更新题目；父题目、冗余统计字段不允许外部修改
        ExamQuestionDO updateObj = buildQuestionDO(updateReqVO);
        updateObj.setId(question.getId());
        updateObj.setParentId(null);
        updateObj.setAnswerCount(null);
        updateObj.setCorrectCount(null);
        updateObj.setCorrectRate(null);
        questionMapper.updateById(updateObj);
        // 3. 重建选项、得分点
        deleteOptionsAndPoints(Collections.singletonList(question.getId()));
        insertOptions(question.getId(), updateReqVO.getOptions());
        insertPoints(question.getId(), updateReqVO.getPoints());
        // 4. 重建案例小问
        deleteChildren(question.getId());
        insertChildren(question, updateReqVO.getChildren());
        // 5. 刷新科目、知识点的题目数量（原归属与被修改后的归属都要刷新）
        refreshStatCount(question.getSubjectId(), question.getKnowledgePointId());
        refreshStatCount(updateReqVO.getSubjectId(), updateReqVO.getKnowledgePointId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteQuestion(Long id) {
        // 1. 校验题目存在
        ExamQuestionDO question = validateQuestionExists(id);
        // 2. 级联删除案例小问（连同其选项、得分点）
        deleteChildren(id);
        // 3. 删除题目及其选项、得分点
        deleteOptionsAndPoints(Collections.singletonList(id));
        questionMapper.deleteById(id);
        // 4. 刷新科目、知识点的题目数量
        refreshStatCount(question.getSubjectId(), question.getKnowledgePointId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteQuestionList(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        ids.forEach(this::deleteQuestion);
    }

    @Override
    public ExamQuestionRespVO getQuestion(Long id) {
        // 1. 获得题目，并拼接选项、得分点
        ExamQuestionDO question = validateQuestionExists(id);
        ExamQuestionRespVO respVO = BeanUtils.toBean(question, ExamQuestionRespVO.class);
        respVO.setOptions(selectOptionList(id));
        respVO.setPoints(selectPointList(id));
        // 2. 拼接案例小问（含各自的选项、得分点）
        List<ExamQuestionDO> children = questionMapper.selectListByParentId(id);
        List<ExamQuestionChildRespVO> childList = BeanUtils.toBean(children, ExamQuestionChildRespVO.class);
        fillChildOptionsAndPoints(childList);
        respVO.setChildren(childList);
        return respVO;
    }

    @Override
    public PageResult<ExamQuestionRespVO> getQuestionPage(ExamQuestionPageReqVO pageReqVO) {
        PageResult<ExamQuestionDO> pageResult = questionMapper.selectPage(pageReqVO,
                new LambdaQueryWrapperX<ExamQuestionDO>()
                        .eqIfPresent(ExamQuestionDO::getSubjectId, pageReqVO.getSubjectId())
                        .eqIfPresent(ExamQuestionDO::getKnowledgePointId, pageReqVO.getKnowledgePointId())
                        .eqIfPresent(ExamQuestionDO::getType, pageReqVO.getType())
                        .eqIfPresent(ExamQuestionDO::getDifficulty, pageReqVO.getDifficulty())
                        .eqIfPresent(ExamQuestionDO::getSource, pageReqVO.getSource())
                        .eqIfPresent(ExamQuestionDO::getSourceYear, pageReqVO.getSourceYear())
                        .eqIfPresent(ExamQuestionDO::getStatus, pageReqVO.getStatus())
                        .likeIfPresent(ExamQuestionDO::getContent, pageReqVO.getContent())
                        .betweenIfPresent(ExamQuestionDO::getCreateTime, pageReqVO.getCreateTime())
                        .orderByDesc(ExamQuestionDO::getId));
        return BeanUtils.toBean(pageResult, ExamQuestionRespVO.class);
    }

    @Override
    public List<ExamQuestionOptionSaveVO> getOptionList(Long questionId) {
        return selectOptionList(questionId);
    }

    @Override
    public List<ExamQuestionPointSaveVO> getPointList(Long questionId) {
        return selectPointList(questionId);
    }

    // ========== 校验逻辑 ==========

    private ExamQuestionDO validateQuestionExists(Long id) {
        ExamQuestionDO question = id == null ? null : questionMapper.selectById(id);
        if (question == null) {
            throw exception(QUESTION_NOT_EXISTS);
        }
        return question;
    }

    private void validateQuestionSave(ExamQuestionSaveReqVO reqVO) {
        // 校验科目、知识点存在
        if (reqVO.getSubjectId() == null || subjectMapper.selectById(reqVO.getSubjectId()) == null) {
            throw exception(SUBJECT_NOT_EXISTS);
        }
        if (reqVO.getKnowledgePointId() != null && reqVO.getKnowledgePointId() > 0
                && knowledgePointMapper.selectById(reqVO.getKnowledgePointId()) == null) {
            throw exception(KNOWLEDGE_POINT_NOT_EXISTS);
        }
        // 校验题型合法
        Integer type = reqVO.getType();
        if (ExamQuestionTypeEnum.valueOf(type) == null) {
            throw exception(QUESTION_TYPE_INVALID);
        }
        // 选择题至少两个选项
        if ((Objects.equals(ExamQuestionTypeEnum.SINGLE_CHOICE.getType(), type)
                || Objects.equals(ExamQuestionTypeEnum.MULTIPLE_CHOICE.getType(), type))
                && CollUtil.size(reqVO.getOptions()) < 2) {
            throw exception(QUESTION_OPTION_EMPTY);
        }
        // 客观题必须填写标准答案
        if (ExamQuestionTypeEnum.isObjective(type) && StrUtil.isBlank(reqVO.getAnswer())) {
            throw exception(QUESTION_ANSWER_EMPTY);
        }
        // 案例材料题至少一个小问
        if (Objects.equals(ExamQuestionTypeEnum.CASE_MATERIAL.getType(), type)
                && CollUtil.isEmpty(reqVO.getChildren())) {
            throw exception(QUESTION_SUB_QUESTION_EMPTY);
        }
    }

    // ========== 数据组装逻辑 ==========

    private ExamQuestionDO buildQuestionDO(ExamQuestionSaveReqVO reqVO) {
        ExamQuestionDO question = BeanUtils.toBean(reqVO, ExamQuestionDO.class);
        // 案例材料题的分值，为其小问分值之和
        if (Objects.equals(ExamQuestionTypeEnum.CASE_MATERIAL.getType(), reqVO.getType())
                && CollUtil.isNotEmpty(reqVO.getChildren())) {
            question.setScore(reqVO.getChildren().stream()
                    .map(child -> child.getScore() == null ? BigDecimal.ZERO : child.getScore())
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
        }
        return question;
    }

    private void insertOptions(Long questionId, List<ExamQuestionOptionSaveVO> options) {
        if (CollUtil.isEmpty(options)) {
            return;
        }
        List<ExamQuestionOptionDO> list = BeanUtils.toBean(options, ExamQuestionOptionDO.class);
        list.forEach(option -> {
            option.setId(null);
            option.setQuestionId(questionId);
        });
        questionOptionMapper.insertBatch(list);
    }

    private void insertPoints(Long questionId, List<ExamQuestionPointSaveVO> points) {
        if (CollUtil.isEmpty(points)) {
            return;
        }
        List<ExamQuestionPointDO> list = BeanUtils.toBean(points, ExamQuestionPointDO.class);
        list.forEach(point -> {
            point.setId(null);
            point.setQuestionId(questionId);
        });
        questionPointMapper.insertBatch(list);
    }

    /**
     * 插入案例小问：父题目固定为案例材料题，题型固定为案例小问，科目、知识点缺省时继承材料题
     */
    private void insertChildren(ExamQuestionDO parent, List<ExamQuestionSaveReqVO> children) {
        if (CollUtil.isEmpty(children)) {
            return;
        }
        children.forEach(childReqVO -> {
            ExamQuestionDO child = BeanUtils.toBean(childReqVO, ExamQuestionDO.class);
            child.setId(null);
            child.setParentId(parent.getId());
            child.setType(ExamQuestionTypeEnum.CASE_QUESTION.getType());
            child.setSubjectId(parent.getSubjectId());
            if (child.getKnowledgePointId() == null) {
                child.setKnowledgePointId(parent.getKnowledgePointId());
            }
            questionMapper.insert(child);
            insertOptions(child.getId(), childReqVO.getOptions());
            insertPoints(child.getId(), childReqVO.getPoints());
        });
    }

    private List<ExamQuestionOptionSaveVO> selectOptionList(Long questionId) {
        return BeanUtils.toBean(questionOptionMapper.selectListByQuestionId(questionId), ExamQuestionOptionSaveVO.class);
    }

    private List<ExamQuestionPointSaveVO> selectPointList(Long questionId) {
        return BeanUtils.toBean(questionPointMapper.selectListByQuestionId(questionId), ExamQuestionPointSaveVO.class);
    }

    /**
     * 批量填充案例小问的选项、得分点，避免循环查询
     */
    private void fillChildOptionsAndPoints(List<ExamQuestionChildRespVO> children) {
        if (CollUtil.isEmpty(children)) {
            return;
        }
        List<Long> childIds = convertList(children, ExamQuestionChildRespVO::getId);
        Map<Long, List<ExamQuestionOptionDO>> optionMap = questionOptionMapper.selectListByQuestionIds(childIds)
                .stream().collect(Collectors.groupingBy(ExamQuestionOptionDO::getQuestionId));
        Map<Long, List<ExamQuestionPointDO>> pointMap = questionPointMapper.selectListByQuestionIds(childIds)
                .stream().collect(Collectors.groupingBy(ExamQuestionPointDO::getQuestionId));
        children.forEach(child -> {
            List<ExamQuestionOptionDO> options = optionMap.getOrDefault(child.getId(), Collections.emptyList());
            List<ExamQuestionPointDO> points = pointMap.getOrDefault(child.getId(), Collections.emptyList());
            child.setOptions(BeanUtils.toBean(options, ExamQuestionOptionSaveVO.class));
            child.setPoints(BeanUtils.toBean(points, ExamQuestionPointSaveVO.class));
        });
    }

    // ========== 删除逻辑 ==========

    /**
     * 删除案例材料题下的所有小问（连同其选项、得分点）
     */
    private void deleteChildren(Long parentId) {
        List<ExamQuestionDO> children = questionMapper.selectListByParentId(parentId);
        if (CollUtil.isEmpty(children)) {
            return;
        }
        List<Long> childIds = convertList(children, ExamQuestionDO::getId);
        deleteOptionsAndPoints(childIds);
        questionMapper.deleteByIds(childIds);
    }

    private void deleteOptionsAndPoints(Collection<Long> questionIds) {
        if (CollUtil.isEmpty(questionIds)) {
            return;
        }
        questionOptionMapper.deleteBatch(ExamQuestionOptionDO::getQuestionId, questionIds);
        questionPointMapper.deleteBatch(ExamQuestionPointDO::getQuestionId, questionIds);
    }

    /**
     * 刷新科目、知识点的题目数量（冗余统计，供列表展示）
     */
    private void refreshStatCount(Long subjectId, Long knowledgePointId) {
        if (subjectId != null) {
            Long count = questionMapper.selectCount(new LambdaQueryWrapperX<ExamQuestionDO>()
                    .eq(ExamQuestionDO::getSubjectId, subjectId));
            ExamSubjectDO updateObj = new ExamSubjectDO();
            updateObj.setId(subjectId);
            updateObj.setQuestionCount(count.intValue());
            subjectMapper.updateById(updateObj);
        }
        if (knowledgePointId != null && knowledgePointId > 0) {
            Long count = questionMapper.selectCount(new LambdaQueryWrapperX<ExamQuestionDO>()
                    .eq(ExamQuestionDO::getKnowledgePointId, knowledgePointId));
            ExamKnowledgePointDO updateObj = new ExamKnowledgePointDO();
            updateObj.setId(knowledgePointId);
            updateObj.setQuestionCount(count.intValue());
            knowledgePointMapper.updateById(updateObj);
        }
    }

}
