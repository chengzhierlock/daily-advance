package com.chengzhi.dailyadvance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("checkin")
public class Checkin {

    @TableId(type = IdType.AUTO)
    private Long id;

    private LocalDate checkinDate;
    private String subject;
    private Integer newCount;
    private Integer reviewCount;
    private Integer practiceCount;
    private Integer streak;
    private LocalDateTime createdAt;
}
