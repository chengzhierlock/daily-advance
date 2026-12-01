package com.chengzhi.dailyadvance.dto;

import lombok.Data;

@Data
public class CompleteRequest {

    private Long taskId;
    private String result;
    /** 主观题用户作答（选填） */
    private String userAnswer;
    /** AI 判分 0-100（选填） */
    private Integer aiScore;
    /** AI 评语（选填） */
    private String aiFeedback;
}
