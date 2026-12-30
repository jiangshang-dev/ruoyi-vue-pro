package cn.iocoder.yudao.module.exam.service.question;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionOptionSaveVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionPointSaveVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.question.vo.ExamQuestionSaveReqVO;
import jakarta.validation.Valid;

import java.util.List;

/**
 * 题目 Service 接口
 */
public interface ExamQuestionService {

    /**
     * 创建题目（含选项、得分点、案例小问）
     *
     * @param createReqVO 创建信息
     * @return 题目编号
     */
    Long createQuestion(@Valid ExamQuestionSaveReqVO createReqVO);

    /**
     * 更新题目（含选项、得分点、案例小问）
     *
     * @param updateReqVO 更新信息
     */
    void updateQuestion(@Valid ExamQuestionSaveReqVO updateReqVO);

    /**
     * 删除题目（案例材料题级联删除小问）
     *
     * @param id 题目编号
     */
    void deleteQuestion(Long id);

    /**
     * 批量删除题目
     *
     * @param ids 题目编号数组
     */
    void deleteQuestionList(List<Long> ids);

    /**
     * 获得题目详情（含选项、得分点、案例小问）
     *
     * @param id 题目编号
     * @return 题目详情
     */
    ExamQuestionRespVO getQuestion(Long id);

    /**
     * 获得题目分页
     *
     * @param pageReqVO 分页查询条件
     * @return 题目分页
     */
    PageResult<ExamQuestionRespVO> getQuestionPage(ExamQuestionPageReqVO pageReqVO);

    /**
     * 获得题目的选项列表
     *
     * @param questionId 题目编号
     * @return 选项列表
     */
    List<ExamQuestionOptionSaveVO> getOptionList(Long questionId);

    /**
     * 获得题目的得分点列表
     *
     * @param questionId 题目编号
     * @return 得分点列表
     */
    List<ExamQuestionPointSaveVO> getPointList(Long questionId);

}
