package com.chengzhi.dailyadvance.dto;

import lombok.Data;

@Data
public class AiAskRequest {

    /** 卡片 ID（提供题目+参考答案作为上下文） */
    private Long cardId;

    /** 用户的追问 */
    private String question;

    /** 可选：直接给题目上下文（不传 cardId 时用） */
    private String context;
}
