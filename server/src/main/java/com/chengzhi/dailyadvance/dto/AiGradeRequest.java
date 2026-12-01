package com.chengzhi.dailyadvance.dto;

import lombok.Data;

@Data
public class AiGradeRequest {

    /** 每日任务 ID（主观题所在任务） */
    private Long taskId;

    /** 用户作答 */
    private String userAnswer;
}
