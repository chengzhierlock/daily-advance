package com.chengzhi.dailyadvance.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
public class TodayVO {

    private LocalDate date;
    private String subject;
    private boolean checkedIn;
    private int streak;
    private int dailyNew;
    private List<TaskVO> tasks;
    private Progress progress;
    /** 三科卡片数，供科目切换器显示角标：[{subject:'408', total:68, learned:6}, ...] */
    private List<Map<String, Object>> subjects;
    /** 当前正在学的章节 */
    private ChapterInfo currentChapter;

    @Data
    public static class ChapterInfo {
        private Long chapterId;
        private String category;
        private Integer chapterNo;
        private String name;
        private String label;
    }

    @Data
    public static class TaskVO {
        private Long taskId;
        private Long cardId;
        private String taskType;
        private String subject;
        private String category;
        private String chapter;
        private String cardType;
        private String question;
        private String answer;
        private String options;
        private String status;
        private String result;
        private String userAnswer;
        private Integer aiScore;
        private String aiFeedback;
    }

    @Data
    public static class Progress {
        private int reviewTotal;
        private int reviewDone;
        private int newTotal;
        private int newDone;
        private int practiceTotal;
        private int practiceDone;
    }
}
