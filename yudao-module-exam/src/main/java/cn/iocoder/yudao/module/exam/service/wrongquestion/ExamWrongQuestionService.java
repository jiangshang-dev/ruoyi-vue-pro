package cn.iocoder.yudao.module.exam.service.wrongquestion;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo.ExamWrongQuestionPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo.ExamWrongQuestionRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.wrongquestion.vo.ExamWrongQuestionUpdateReqVO;
import jakarta.validation.Valid;

import java.util.List;

/**
 * 错题本 Service 接口
 *
 * 错题由交卷判分时自动记录，本 Service 提供查询、标记掌握、删除
 */
public interface ExamWrongQuestionService {

    /**
     * 获得当前登录用户的错题分页
     *
     * @param pageReqVO 分页查询
     * @return 错题分页
     */
    PageResult<ExamWrongQuestionRespVO> getWrongQuestionPage(ExamWrongQuestionPageReqVO pageReqVO);

    /**
     * 更新错题（标记已掌握、备注）
     *
     * @param updateReqVO 更新参数
     */
    void updateWrongQuestion(@Valid ExamWrongQuestionUpdateReqVO updateReqVO);

    /**
     * 删除错题
     *
     * @param id 编号
     */
    void deleteWrongQuestion(Long id);

    /**
     * 批量删除错题
     *
     * @param ids 编号数组
     */
    void deleteWrongQuestionList(List<Long> ids);

    /**
     * 获得当前登录用户未掌握的错题数量
     *
     * @param subjectId 科目编号，可为空
     * @return 数量
     */
    Long getUnmasteredCount(Long subjectId);

}
