package com.chengzhi.dailyadvance.service;

import com.chengzhi.dailyadvance.dto.TodayVO;
import com.chengzhi.dailyadvance.entity.Checkin;
import com.chengzhi.dailyadvance.entity.StudyCard;

import java.util.List;
import java.util.Map;

public interface StudyService {

    TodayVO getToday();

    void complete(Long taskId, String result);

    Map<String, Object> getStats();

    List<Checkin> getCalendar(int year, int month);

    List<StudyCard> listCards(String subject, String category);

    Long createCard(StudyCard card);
}
