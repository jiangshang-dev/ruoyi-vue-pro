package cn.iocoder.yudao.module.exam.service.knowledgepoint;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo.ExamKnowledgePointPageReqVO;
import cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo.ExamKnowledgePointRespVO;
import cn.iocoder.yudao.module.exam.controller.admin.knowledgepoint.vo.ExamKnowledgePointSaveReqVO;
import cn.iocoder.yudao.module.exam.dal.dataobject.knowledge.ExamKnowledgePointDO;

import java.util.List;

/**
 * 知识点 Service 接口
 */
public interface ExamKnowledgePointService {

    /**
     * 创建知识点
     *
     * @param createReqVO 创建信息
     * @return 知识点编号
     */
    Long createKnowledgePoint(ExamKnowledgePointSaveReqVO createReqVO);

    /**
     * 更新知识点
     *
     * @param updateReqVO 更新信息
     */
    void updateKnowledgePoint(ExamKnowledgePointSaveReqVO updateReqVO);

    /**
     * 删除知识点
     *
     * @param id 知识点编号
     */
    void deleteKnowledgePoint(Long id);

    /**
     * 批量删除知识点
     *
     * @param ids 知识点编号数组
     */
    void deleteKnowledgePointList(List<Long> ids);

    /**
     * 获得知识点
     *
     * @param id 知识点编号
     * @return 知识点
     */
    ExamKnowledgePointDO getKnowledgePoint(Long id);

    /**
     * 获得知识点列表，按 sort 升序
     *
     * @param subjectId 科目编号，为空时查询全部
     * @param status    状态，为空时查询全部
     * @return 知识点列表
     */
    List<ExamKnowledgePointDO> getKnowledgePointList(Long subjectId, Integer status);

    /**
     * 获得知识点分页
     *
     * @param pageReqVO 分页查询
     * @return 知识点分页
     */
    PageResult<ExamKnowledgePointRespVO> getKnowledgePointPage(ExamKnowledgePointPageReqVO pageReqVO);

    /**
     * 获得开启状态的知识点列表，用于下拉选项
     *
     * @param subjectId 科目编号，为空时查询全部
     * @return 知识点列表
     */
    List<ExamKnowledgePointDO> getKnowledgePointSimpleList(Long subjectId);

}
