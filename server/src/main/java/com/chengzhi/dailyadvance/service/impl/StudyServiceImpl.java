package com.chengzhi.dailyadvance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chengzhi.dailyadvance.dto.TodayVO;
import com.chengzhi.dailyadvance.entity.CardProgress;
import com.chengzhi.dailyadvance.entity.Checkin;
import com.chengzhi.dailyadvance.entity.DailyTask;
import com.chengzhi.dailyadvance.entity.StudyCard;
import com.chengzhi.dailyadvance.mapper.CardProgressMapper;
import com.chengzhi.dailyadvance.mapper.CheckinMapper;
import com.chengzhi.dailyadvance.mapper.DailyTaskMapper;
import com.chengzhi.dailyadvance.mapper.StudyCardMapper;
import com.chengzhi.dailyadvance.service.StudyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudyServiceImpl implements StudyService {

    @Value("${app.daily-new:6}")
    private int dailyNew;

    @Value("${app.max-review:20}")
    private int maxReview;

    @Value("${app.practice-count:3}")
    private int practiceCount;

    @Autowired private StudyCardMapper cardMapper;
    @Autowired private CardProgressMapper progressMapper;
    @Autowired private DailyTaskMapper taskMapper;
    @Autowired private CheckinMapper checkinMapper;

    private static final int[] INTERVAL_DAYS = {1, 3, 7, 14, 30, 60};

    @Override
    public TodayVO getToday() {
        LocalDate today = LocalDate.now();
        ensureTasks(today);

        List<TodayVO.TaskVO> tasks = taskMapper.selectTodayTasks(today);
        TodayVO.Progress progress = new TodayVO.Progress();
        for (TodayVO.TaskVO task : tasks) {
            boolean done = "DONE".equals(task.getStatus());
            switch (task.getTaskType()) {
                case "REVIEW" -> {
                    progress.setReviewTotal(progress.getReviewTotal() + 1);
                    if (done) progress.setReviewDone(progress.getReviewDone() + 1);
                }
                case "NEW" -> {
                    progress.setNewTotal(progress.getNewTotal() + 1);
                    if (done) progress.setNewDone(progress.getNewDone() + 1);
                }
                case "PRACTICE" -> {
                    progress.setPracticeTotal(progress.getPracticeTotal() + 1);
                    if (done) progress.setPracticeDone(progress.getPracticeDone() + 1);
                }
                default -> { }
            }
        }

        Checkin todayCheckin = checkinMapper.selectByDate(today);
        TodayVO vo = new TodayVO();
        vo.setDate(today);
        vo.setTasks(tasks);
        vo.setProgress(progress);
        vo.setDailyNew(dailyNew);
        vo.setCheckedIn(todayCheckin != null);
        vo.setStreak(todayCheckin != null ? todayCheckin.getStreak() : latestStreak());
        return vo;
    }

    private int latestStreak() {
        Checkin last = checkinMapper.selectOne(Wrappers.<Checkin>lambdaQuery()
                .orderByDesc(Checkin::getCheckinDate).last("LIMIT 1"));
        return last == null ? 0 : last.getStreak();
    }

    private void ensureTasks(LocalDate today) {
        if (taskMapper.countByDate(today) > 0) return;

        for (CardProgress p : progressMapper.selectDue(today, maxReview)) {
            insertTask(today, p.getCardId(), "REVIEW");
        }
        for (StudyCard card : cardMapper.selectNewCards(dailyNew)) {
            insertTask(today, card.getId(), "NEW");
        }
        for (CardProgress p : progressMapper.selectFamiliar(practiceCount)) {
            insertTask(today, p.getCardId(), "PRACTICE");
        }
    }

    private void insertTask(LocalDate date, Long cardId, String type) {
        DailyTask task = new DailyTask();
        task.setTaskDate(date);
        task.setCardId(cardId);
        task.setTaskType(type);
        task.setStatus("PENDING");
        try {
            taskMapper.insert(task);
        } catch (DuplicateKeyException ignored) {
            // 同一天同一卡同一类型只生成一次
        }
    }

    @Override
    @Transactional
    public void complete(Long taskId, String result) {
        DailyTask task = taskMapper.selectById(taskId);
        if (task == null || "DONE".equals(task.getStatus())) return;

        task.setStatus("DONE");
        task.setResult(result);
        task.setCompletedAt(LocalDateTime.now());
        taskMapper.updateById(task);

        CardProgress progress = progressMapper.selectByCardId(task.getCardId());
        boolean isNew = false;
        if (progress == null) {
            progress = new CardProgress();
            progress.setCardId(task.getCardId());
            progress.setFamiliarity(0);
            progress.setReviewCount(0);
            progress.setWrongCount(0);
            isNew = true;
        }

        int familiarity = progress.getFamiliarity() == null ? 0 : progress.getFamiliarity();
        LocalDate today = LocalDate.now();
        switch (result) {
            case "AGAIN", "WRONG" -> {
                familiarity = 0;
                progress.setNextReviewAt(today.plusDays(1));
                progress.setWrongCount(progress.getWrongCount() + 1);
            }
            case "HARD" -> {
                familiarity = Math.max(1, familiarity);
                progress.setNextReviewAt(today.plusDays(3));
            }
            case "GOOD", "RIGHT" -> {
                familiarity = Math.min(5, familiarity + 1);
                progress.setNextReviewAt(today.plusDays(INTERVAL_DAYS[familiarity - 1]));
            }
            default -> throw new IllegalArgumentException("未知的学习结果: " + result);
        }

        progress.setFamiliarity(familiarity);
        progress.setReviewCount(progress.getReviewCount() + 1);
        progress.setLastReviewAt(LocalDateTime.now());
        if (isNew) {
            progressMapper.insert(progress);
        } else {
            progressMapper.updateById(progress);
        }

        tryCheckin(today);
    }

    private void tryCheckin(LocalDate today) {
        if (checkinMapper.selectByDate(today) != null) return;
        if (taskMapper.countPendingRequired(today) > 0) return;

        Checkin checkin = new Checkin();
        checkin.setCheckinDate(today);
        checkin.setNewCount(taskMapper.countDoneByType(today, "NEW").intValue());
        checkin.setReviewCount(taskMapper.countDoneByType(today, "REVIEW").intValue());
        checkin.setPracticeCount(taskMapper.countDoneByType(today, "PRACTICE").intValue());

        Checkin yesterday = checkinMapper.selectByDate(today.minusDays(1));
        checkin.setStreak(yesterday == null ? 1 : yesterday.getStreak() + 1);
        checkinMapper.insert(checkin);
    }

    @Override
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCards", cardMapper.selectCount(Wrappers.<StudyCard>lambdaQuery()
                .eq(StudyCard::getStatus, 1)));
        stats.put("learnedCards", progressMapper.selectCount(null));
        stats.put("masteredCards", progressMapper.selectCount(Wrappers.<CardProgress>lambdaQuery()
                .ge(CardProgress::getFamiliarity, 4)));
        stats.put("streak", latestStreak());
        return stats;
    }

    @Override
    public List<Checkin> getCalendar(int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        return checkinMapper.selectByMonth(start, end);
    }

    @Override
    public List<StudyCard> listCards(String subject, String category) {
        LambdaQueryWrapper<StudyCard> query = Wrappers.<StudyCard>lambdaQuery()
                .eq(StudyCard::getStatus, 1);
        if (subject != null && !subject.isBlank()) {
            query.eq(StudyCard::getSubject, subject);
        }
        if (category != null && !category.isBlank()) {
            query.eq(StudyCard::getCategory, category);
        }
        query.orderByAsc(StudyCard::getSortOrder);
        return cardMapper.selectList(query);
    }

    @Override
    public Long createCard(StudyCard card) {
        card.setId(null);
        if (card.getStatus() == null) card.setStatus(1);
        cardMapper.insert(card);
        return card.getId();
    }
}
