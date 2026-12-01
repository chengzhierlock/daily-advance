package com.chengzhi.dailyadvance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 各科目每日任务配额。
 * 主键就是科目代号（DS/CO/OS/CN/MATH/POLITICS），一个科目一行。
 */
@Data
@TableName("subject_config")
public class SubjectConfig {

    @TableId(type = IdType.INPUT)
    private String subject;

    /** 每日新学知识点数 */
    private Integer dailyNew;

    /** 每日复习上限（防爆） */
    private Integer maxReview;

    /** 每日练习题数（当前练习关闭，预留） */
    private Integer practiceCount;

    private LocalDateTime updatedAt;
}
