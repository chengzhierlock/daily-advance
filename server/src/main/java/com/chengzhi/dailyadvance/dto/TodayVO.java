package com.chengzhi.dailyadvance.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class TodayVO {

    private LocalDate date;
    private boolean checkedIn;
    private int streak;
    private int dailyNew;
    private List<TaskVO> tasks;
    private Progress progress;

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
