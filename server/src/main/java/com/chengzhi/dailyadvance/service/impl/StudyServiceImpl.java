package com.chengzhi.dailyadvance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chengzhi.dailyadvance.dto.ChapterVO;
import com.chengzhi.dailyadvance.dto.CompleteRequest;
import com.chengzhi.dailyadvance.dto.TodayVO;
import com.chengzhi.dailyadvance.entity.CardProgress;
import com.chengzhi.dailyadvance.entity.Chapter;
import com.chengzhi.dailyadvance.entity.Checkin;
import com.chengzhi.dailyadvance.entity.DailyTask;
import com.chengzhi.dailyadvance.entity.StudyCard;
import com.chengzhi.dailyadvance.mapper.CardProgressMapper;
import com.chengzhi.dailyadvance.mapper.ChapterMapper;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
    @Autowired private ChapterMapper chapterMapper;

    /** 间隔重复：熟悉度 1→1天 2→3天 3→7天 4→14天 5→30天 6→60天 */
    private static final int[] INTERVAL_DAYS = {1, 3, 7, 14, 30, 60};
    private static final String DEFAULT_SUBJECT = "408";

    private String normalize(String subject) {
        return (subject == null || subject.isBlank()) ? DEFAULT_SUBJECT : subject;
    }

    @Override
    public TodayVO getToday(String subjectParam) {
        String subject = normalize(subjectParam);
        LocalDate today = LocalDate.now();
        ensureTasks(today, subject);

        List<TodayVO.TaskVO> tasks = taskMapper.selectTodayTasks(today, subject);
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

        Checkin todayCheckin = checkinMapper.selectByDate(today, subject);
        TodayVO vo = new TodayVO();
        vo.setDate(today);
        vo.setSubject(subject);
        vo.setTasks(tasks);
        vo.setProgress(progress);
        vo.setDailyNew(dailyNew);
        vo.setCheckedIn(todayCheckin != null);
        vo.setStreak(todayCheckin != null ? todayCheckin.getStreak() : latestStreak(subject));
        vo.setSubjects(buildSubjectSummary());
        // 当前章信息（按章推进的核心展示）
        Chapter current = chapterMapper.selectCurrentChapter(subject);
        if (current != null) {
            TodayVO.ChapterInfo info = new TodayVO.ChapterInfo();
            info.setChapterId(current.getId());
            info.setCategory(current.getCategory());
            info.setChapterNo(current.getChapterNo());
            info.setName(current.getName());
            info.setLabel("第" + current.getChapterNo() + "章 " + current.getName());
            vo.setCurrentChapter(info);
        }
        return vo;
    }

    /** 三科卡片总数/已学数，供切换器角标 */
    private List<Map<String, Object>> buildSubjectSummary() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (String s : new String[]{"408", "MATH", "POLITICS"}) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("subject", s);
            item.put("total", cardMapper.countBySubject(s));
            item.put("learned", progressMapper.countLearnedBySubject(s));
            result.add(item);
        }
        return result;
    }

    private int latestStreak(String subject) {
        Checkin last = checkinMapper.selectLatestBySubject(subject);
        return last == null ? 0 : last.getStreak();
    }

    /**
     * 按章节顺序推进生成任务包：
     * - 新学：只从「当前章」取 KNOWLEDGE 知识点，学完才进下一章，不跳章
     * - 复习：该科所有到期卡片（复习按遗忘曲线，不受章节限制）
     * - 练习：暂时关闭（用户当前只要过知识点，题目后置）
     */
    private void ensureTasks(LocalDate today, String subject) {
        if (taskMapper.countByDate(today, subject) > 0) return;

        // 复习：跨章，按到期日
        for (CardProgress p : progressMapper.selectDue(today, subject, maxReview)) {
            insertTask(today, subject, p.getCardId(), "REVIEW");
        }
        // 新学：只从当前章取知识点
        Chapter current = chapterMapper.selectCurrentChapter(subject);
        if (current != null) {
            for (StudyCard card : cardMapper.selectNewCardsByChapter(current.getId(), dailyNew)) {
                insertTask(today, subject, card.getId(), "NEW");
            }
        }
        // 练习题暂时关闭（用户明确：先过知识，题目后置）
    }

    private void insertTask(LocalDate date, String subject, Long cardId, String type) {
        DailyTask task = new DailyTask();
        task.setTaskDate(date);
        task.setSubject(subject);
        task.setCardId(cardId);
        task.setTaskType(type);
        task.setStatus("PENDING");
        try {
            taskMapper.insert(task);
        } catch (DuplicateKeyException ignored) {
            // 同日同科同卡同类型只生成一次
        }
    }

    @Override
    @Transactional
    public String complete(CompleteRequest request) {
        Long taskId = request.getTaskId();
        String result = request.getResult();
        DailyTask task = taskMapper.selectById(taskId);
        if (task == null || "DONE".equals(task.getStatus())) {
            return task == null ? DEFAULT_SUBJECT : task.getSubject();
        }
        String taskSubject = normalize(task.getSubject());

        task.setStatus("DONE");
        task.setResult(result);
        task.setCompletedAt(LocalDateTime.now());
        if (request.getUserAnswer() != null) task.setUserAnswer(request.getUserAnswer());
        if (request.getAiScore() != null) task.setAiScore(request.getAiScore());
        if (request.getAiFeedback() != null) task.setAiFeedback(request.getAiFeedback());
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

        tryCheckin(today, taskSubject);
        return taskSubject;
    }

    /** 该科必做任务清零 → 该科自动打卡，连续天数独立计算 */
    private void tryCheckin(LocalDate today, String subject) {
        if (checkinMapper.selectByDate(today, subject) != null) return;
        if (taskMapper.countPendingRequired(today, subject) > 0) return;

        Checkin checkin = new Checkin();
        checkin.setCheckinDate(today);
        checkin.setSubject(subject);
        checkin.setNewCount(taskMapper.countDoneByType(today, subject, "NEW").intValue());
        checkin.setReviewCount(taskMapper.countDoneByType(today, subject, "REVIEW").intValue());
        checkin.setPracticeCount(taskMapper.countDoneByType(today, subject, "PRACTICE").intValue());

        Checkin yesterday = checkinMapper.selectByDate(today.minusDays(1), subject);
        checkin.setStreak(yesterday == null ? 1 : yesterday.getStreak() + 1);
        checkinMapper.insert(checkin);
    }

    @Override
    public Map<String, Object> getStats(String subjectParam) {
        String subject = normalize(subjectParam);
        Map<String, Object> stats = new HashMap<>();
        stats.put("subject", subject);
        stats.put("totalCards", cardMapper.countBySubject(subject));
        stats.put("learnedCards", progressMapper.countLearnedBySubject(subject));
        stats.put("masteredCards", progressMapper.countMasteredBySubject(subject));
        stats.put("streak", latestStreak(subject));
        return stats;
    }

    @Override
    public List<Checkin> getCalendar(String subjectParam, int year, int month) {
        String subject = normalize(subjectParam);
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        return checkinMapper.selectByMonth(subject, start, end);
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

    @Override
    public StudyCard getCardByTask(Long taskId) {
        DailyTask task = taskMapper.selectById(taskId);
        return task == null ? null : cardMapper.selectById(task.getCardId());
    }

    @Override
    public List<ChapterVO> getChapters(String subjectParam) {
        String subject = normalize(subjectParam);
        List<ChapterVO> chapters = chapterMapper.selectChapterTree(subject);
        Chapter current = chapterMapper.selectCurrentChapter(subject);
        Long currentId = current == null ? null : current.getId();
        for (ChapterVO ch : chapters) {
            ch.setCurrent(ch.getChapterId().equals(currentId));
            int total = ch.getTotal() == null ? 0 : ch.getTotal();
            int learned = ch.getLearned() == null ? 0 : ch.getLearned();
            ch.setPercent(total == 0 ? 0 : Math.round(learned * 100f / total));
        }
        return chapters;
    }
}
