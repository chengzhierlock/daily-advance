package com.chengzhi.dailyadvance.service;

import com.chengzhi.dailyadvance.dto.ChapterVO;
import com.chengzhi.dailyadvance.dto.CompleteRequest;
import com.chengzhi.dailyadvance.dto.TodayVO;
import com.chengzhi.dailyadvance.entity.Checkin;
import com.chengzhi.dailyadvance.entity.StudyCard;
import com.chengzhi.dailyadvance.entity.SubjectConfig;

import java.util.List;
import java.util.Map;

public interface StudyService {

    /** 按科目取今日任务包 */
    TodayVO getToday(String subject);

    /** 完成任务（支持主观题作答 + AI 判分结果落库），返回该任务所属科目 */
    String complete(CompleteRequest request);

    /** 按科目统计 */
    Map<String, Object> getStats(String subject);

    /** 按科目查打卡日历 */
    List<Checkin> getCalendar(String subject, int year, int month);

    /** 卡片列表：可按科目 / 分类 / 章节筛选（章节用于章节页点进去看本章卡片） */
    List<StudyCard> listCards(String subject, String category, Long chapterId);

    /** 某天某科的学习详情（进度页点日历格子查看） */
    Map<String, Object> getDayDetail(String subject, java.time.LocalDate date);

    Long createCard(StudyCard card);

    /** 取某任务的卡片（供 AI 判分用） */
    StudyCard getCardByTask(Long taskId);

    /** 章节树（带进度），供章节地图页 */
    List<ChapterVO> getChapters(String subject);

    /** 六科每日配额 */
    List<SubjectConfig> getSubjectConfigs();

    /** 更新某科配额（每日新学数等） */
    void updateSubjectConfig(SubjectConfig config);

    /** 按新配额重排今日未完成任务 */
    void refreshToday(String subject);
}
