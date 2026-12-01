package com.chengzhi.dailyadvance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("card_progress")
public class CardProgress {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long cardId;
    private Integer familiarity;
    private LocalDate nextReviewAt;
    private Integer reviewCount;
    private Integer wrongCount;
    private LocalDateTime lastReviewAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
