package com.chengzhi.dailyadvance.dto;

import lombok.Data;

@Data
public class ChapterVO {

    private Long chapterId;
    private String subject;
    private String category;
    private Integer chapterNo;
    private String name;
    private Integer sortOrder;
    /** 该章知识点总数 */
    private Integer total;
    /** 已学过的知识点数 */
    private Integer learned;
    /** 已掌握数（熟悉度>=4） */
    private Integer mastered;
    /** 是否当前章（后端填充） */
    private boolean current;
    /** 完成百分比（后端填充） */
    private Integer percent;

    public String getLabel() {
        return "第" + chapterNo + "章 " + name;
    }
}
