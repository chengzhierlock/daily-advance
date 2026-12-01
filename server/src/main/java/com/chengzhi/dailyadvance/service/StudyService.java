package com.chengzhi.dailyadvance.service;

import com.chengzhi.dailyadvance.dto.ChapterVO;
import com.chengzhi.dailyadvance.dto.CompleteRequest;
import com.chengzhi.dailyadvance.dto.TodayVO;
import com.chengzhi.dailyadvance.entity.Checkin;
import com.chengzhi.dailyadvance.entity.StudyCard;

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

    List<StudyCard> listCards(String subject, String category);

    Long createCard(StudyCard card);

    /** 取某任务的卡片（供 AI 判分用） */
    StudyCard getCardByTask(Long taskId);

    /** 章节树（带进度），供章节地图页 */
    List<ChapterVO> getChapters(String subject);
}
