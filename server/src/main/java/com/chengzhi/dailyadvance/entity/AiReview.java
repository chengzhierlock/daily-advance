package com.chengzhi.dailyadvance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_review")
public class AiReview {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long taskId;
    private Long cardId;
    private String subject;
    private String userAnswer;
    private String referenceAnswer;
    private Integer score;
    private String verdict;
    private String feedback;
    private String model;
    private LocalDateTime createdAt;
}
