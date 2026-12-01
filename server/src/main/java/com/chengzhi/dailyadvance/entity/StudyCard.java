package com.chengzhi.dailyadvance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("study_card")
public class StudyCard {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String subject;
    private String category;
    private Long chapterId;
    private String cardType;
    private String chapter;
    private String question;
    private String answer;
    private String options;
    private Integer difficulty;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
