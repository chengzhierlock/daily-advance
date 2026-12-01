package com.chengzhi.dailyadvance.dto;

import lombok.Data;

@Data
public class AiAskVO {

    private boolean available;
    private String message;
    /** AI 回答（Markdown 文本） */
    private String answer;
    private String model;

    public static AiAskVO unavailable(String msg) {
        AiAskVO vo = new AiAskVO();
        vo.setAvailable(false);
        vo.setMessage(msg);
        return vo;
    }
}
