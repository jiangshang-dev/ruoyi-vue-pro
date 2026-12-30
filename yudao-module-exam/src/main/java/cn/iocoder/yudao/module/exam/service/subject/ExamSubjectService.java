package cn.iocoder.yudao.module.exam.service.subject;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.subject.vo.ExamSubjectSaveReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.subject.ExamSubjectDO;

import java.util.List;

/**
 * 考试科目 Service 接口
 */
public interface ExamSubjectService {

    /**
     * 创建考试科目
     *
     * @param createReqVO 创建信息
     * @return 科目编号
     */
    Long createSubject(ExamSubjectSaveReqVO createReqVO);

    /**
     * 更新考试科目
     *
     * @param updateReqVO 更新信息
     */
    void updateSubject(ExamSubjectSaveReqVO updateReqVO);

    /**
     * 删除考试科目
     *
     * @param id 科目编号
     */
    void deleteSubject(Long id);

    /**
     * 批量删除考试科目
     *
     * @param ids 科目编号数组
     */
    void deleteSubjectList(List<Long> ids);

    /**
     * 获得考试科目
     *
     * @param id 科目编号
     * @return 考试科目
     */
    ExamSubjectDO getSubject(Long id);

    /**
     * 获得考试科目列表
     *
     * @param categoryId 考试大类编号，为空时查询全部
     * @param status     状态，为空时查询全部
     * @return 科目列表
     */
    List<ExamSubjectDO> getSubjectList(Long categoryId, Integer status);

    /**
     * 获得考试科目分页
     *
     * @param pageReqVO 分页查询
     * @return 科目分页
     */
    PageResult<ExamSubjectRespVO> getSubjectPage(ExamSubjectPageReqVO pageReqVO);

    /**
     * 获得开启状态的考试科目列表，用于下拉选项
     *
     * @param categoryId 考试大类编号，为空时查询全部
     * @return 科目列表
     */
    List<ExamSubjectDO> getSubjectSimpleList(Long categoryId);

}
