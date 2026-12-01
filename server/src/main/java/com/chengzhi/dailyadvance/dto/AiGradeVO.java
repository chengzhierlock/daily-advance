package com.chengzhi.dailyadvance.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiGradeVO {

    /** 服务是否可用（未配置 DEEPSEEK_API_KEY 时为 false） */
    private boolean available;
    /** 提示信息（不可用时说明原因） */
    private String message;
    /** 得分 0-100 */
    private Integer score;
    /** 判定：RIGHT / HARD / WRONG */
    private String verdict;
    /** 总评 */
    private String comment;
    /** 答对的要点 */
    private List<String> hitPoints;
    /** 遗漏的要点 */
    private List<String> missedPoints;
    /** 改进建议 */
    private String suggestion;
    /** 使用的模型 */
    private String model;
    /** 判分记录 ID（落库后返回） */
    private Long reviewId;

    public static AiGradeVO unavailable(String msg) {
        AiGradeVO vo = new AiGradeVO();
        vo.setAvailable(false);
        vo.setMessage(msg);
        return vo;
    }
}
