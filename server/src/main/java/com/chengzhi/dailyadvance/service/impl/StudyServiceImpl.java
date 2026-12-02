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
import com.chengzhi.dailyadvance.mapper.SubjectConfigMapper;
import com.chengzhi.dailyadvance.entity.SubjectConfig;
import com.chengzhi.dailyadvance.service.StudyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger log = LoggerFactory.getLogger(StudyServiceImpl.class);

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
    @Autowired private SubjectConfigMapper configMapper;

    /** 间隔重复：熟悉度 1→1天 2→3天 3→7天 4→14天 5→30天 6→60天 */
    private static final int[] INTERVAL_DAYS = {1, 3, 7, 14, 30, 60};

    /** 六科：408 拆成四门独立科目，各自进度、打卡、连续天数互不影响 */
    public static final String[] SUBJECTS = {"DS", "CO", "OS", "CN", "MATH", "POLITICS"};
    private static final String DEFAULT_SUBJECT = "DS";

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
        vo.setDailyNew(quota(subject).getDailyNew());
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

    /** 六科各自卡片总数/已学数，供切换器角标 */
    private List<Map<String, Object>> buildSubjectSummary() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (String s : SUBJECTS) {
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
        ensureTasks(today, subject, false);
    }

    private void ensureTasks(LocalDate today, String subject, boolean force) {
        if (!force && taskMapper.countByDate(today, subject) > 0) return;

        SubjectConfig quota = quota(subject);
        // 复习：跨章，按到期日
        for (CardProgress p : progressMapper.selectDue(today, subject, quota.getMaxReview())) {
            insertTask(today, subject, p.getCardId(), "REVIEW");
        }
        // 新学：只从当前章取知识点；当天已学过的要扣掉，保证"N 张/天"是当天总数而不是追加数
        Chapter current = chapterMapper.selectCurrentChapter(subject);
        if (current != null) {
            int alreadyNew = taskMapper.countDoneByType(today, subject, "NEW").intValue();
            int need = Math.max(0, quota.getDailyNew() - alreadyNew);
            if (need > 0) {
                for (StudyCard card : cardMapper.selectNewCardsByChapter(current.getId(), need)) {
                    insertTask(today, subject, card.getId(), "NEW");
                }
            }
        }
        // 练习：只出"该章知识点已全部学完"的题，按章节顺序取，避免没学就做题
        int practiceNeed = Math.max(0, quota.getPracticeCount()
                - taskMapper.countDoneByType(today, subject, "PRACTICE").intValue());
        if (practiceNeed > 0) {
            for (StudyCard card : cardMapper.selectPracticeCards(subject, practiceNeed)) {
                insertTask(today, subject, card.getId(), "PRACTICE");
            }
        }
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
    public List<StudyCard> listCards(String subject, String category, Long chapterId) {
        LambdaQueryWrapper<StudyCard> query = Wrappers.<StudyCard>lambdaQuery()
                .eq(StudyCard::getStatus, 1);
        if (subject != null && !subject.isBlank()) {
            query.eq(StudyCard::getSubject, subject);
        }
        if (category != null && !category.isBlank()) {
            query.eq(StudyCard::getCategory, category);
        }
        if (chapterId != null) {
            query.eq(StudyCard::getChapterId, chapterId);
        }
        query.orderByAsc(StudyCard::getSortOrder);
        return cardMapper.selectList(query);
    }

    @Override
    public Map<String, Object> getDayDetail(String subject, LocalDate date) {
        List<TodayVO.TaskVO> tasks = taskMapper.selectTodayTasks(date, subject);
        Checkin ck = checkinMapper.selectByDate(date, subject);

        int newTotal = 0, newDone = 0, reviewTotal = 0, reviewDone = 0, done = 0;
        for (TodayVO.TaskVO t : tasks) {
            boolean isDone = "DONE".equals(t.getStatus());
            if (isDone) done++;
            if ("NEW".equals(t.getTaskType())) {
                newTotal++;
                if (isDone) newDone++;
            } else if ("REVIEW".equals(t.getTaskType())) {
                reviewTotal++;
                if (isDone) reviewDone++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("date", date.toString());
        result.put("subject", subject);
        result.put("checked", ck != null);
        result.put("total", tasks.size());
        result.put("done", done);
        result.put("newTotal", newTotal);
        result.put("newDone", newDone);
        result.put("reviewTotal", reviewTotal);
        result.put("reviewDone", reviewDone);
        // 只回传展示需要的字段，避免把整张卡（含答案、AI 反馈）都塞进日历弹层
        List<Map<String, Object>> items = new ArrayList<>();
        for (TodayVO.TaskVO t : tasks) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("taskId", t.getTaskId());
            item.put("cardId", t.getCardId());
            item.put("taskType", t.getTaskType());
            item.put("cardType", t.getCardType());
            item.put("chapter", t.getChapter());
            item.put("question", t.getQuestion());
            item.put("status", t.getStatus());
            item.put("result", t.getResult());
            items.add(item);
        }
        result.put("items", items);
        return result;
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

    // ------------------------------------------------------------------
    // 科目配额：优先读 subject_config 表，表不存在或没这行时回退 application.yml
    // ------------------------------------------------------------------

    /** 取某科配额（永远返回非 null，字段都已填好） */
    private SubjectConfig quota(String subject) {
        SubjectConfig c = null;
        try {
            c = configMapper.selectById(subject);
        } catch (Exception e) {
            // 还没执行 migration-004、表不存在时走这里，退化为 yml 配置，不影响主流程
            log.warn("读取 subject_config 失败（可能未执行 migration-004），回退 application.yml：{}", e.getMessage());
        }
        if (c == null) {
            c = new SubjectConfig();
            c.setSubject(subject);
        }
        if (c.getDailyNew() == null) c.setDailyNew(dailyNew);
        if (c.getMaxReview() == null) c.setMaxReview(maxReview);
        if (c.getPracticeCount() == null) c.setPracticeCount(practiceCount);
        return c;
    }

    @Override
    public List<SubjectConfig> getSubjectConfigs() {
        List<SubjectConfig> list = new ArrayList<>();
        for (String s : SUBJECTS) {
            list.add(quota(s));
        }
        return list;
    }

    @Override
    public void updateSubjectConfig(SubjectConfig input) {
        if (input == null || input.getSubject() == null || input.getSubject().isBlank()) {
            throw new IllegalArgumentException("科目不能为空");
        }
        String subject = input.getSubject().trim();
        SubjectConfig exist = null;
        try {
            exist = configMapper.selectById(subject);
        } catch (Exception e) {
            throw new IllegalStateException("subject_config 表不存在，请先执行 sql/migration-004-split-408.sql");
        }
        boolean insert = exist == null;
        if (insert) {
            exist = new SubjectConfig();
            exist.setSubject(subject);
            exist.setDailyNew(dailyNew);
            exist.setMaxReview(maxReview);
            exist.setPracticeCount(practiceCount);
        }
        if (input.getDailyNew() != null) exist.setDailyNew(clamp(input.getDailyNew(), 1, 30));
        if (input.getMaxReview() != null) exist.setMaxReview(clamp(input.getMaxReview(), 1, 200));
        if (input.getPracticeCount() != null) exist.setPracticeCount(clamp(input.getPracticeCount(), 0, 50));
        if (insert) {
            configMapper.insert(exist);
        } else {
            configMapper.updateById(exist);
        }
    }

    /** 越界时贴到边界，不做静默回退，避免"输入 99 变成 6"这种迷惑行为 */
    private int clamp(int value, int min, int max) {
        return Math.min(max, Math.max(min, value));
    }

    /** 每日任务量改完立刻重排今天：删掉未完成的任务，按新配额重新生成 */
    @Override
    @Transactional
    public void refreshToday(String subjectParam) {
        String subject = normalize(subjectParam);
        LocalDate today = LocalDate.now();
        taskMapper.deletePending(today, subject);
        ensureTasks(today, subject, true);
    }
}
