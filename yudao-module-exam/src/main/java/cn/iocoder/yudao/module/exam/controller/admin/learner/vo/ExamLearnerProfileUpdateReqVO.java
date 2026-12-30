package cn.iocoder.yudao.module.exam.controller.admin.learner.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "管理后台 - 学员个人资料修改 Request VO")
@Data
public class ExamLearnerProfileUpdateReqVO {

    @Schema(description = "昵称", example = "考友1024")
    @Size(max = 64, message = "昵称长度不能超过 64 个字符")
    private String nickname;

    @Schema(description = "头像地址", example = "https://www.iocoder.cn/avatar.png")
    @Size(max = 512, message = "头像地址长度不能超过 512 个字符")
    private String avatar;

    @Schema(description = "个人简介", example = "软考备考中，每天刷题 30 道")
    @Size(max = 200, message = "个人简介长度不能超过 200 个字符")
    private String introduction;

}
