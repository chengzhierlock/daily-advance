package com.chengzhi.dailyadvance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("daily_task")
public class DailyTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    private LocalDate taskDate;
    private String subject;
    private Long cardId;
    private String taskType;
    private String status;
    private String result;
    private String userAnswer;
    private Integer aiScore;
    private String aiFeedback;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
}
