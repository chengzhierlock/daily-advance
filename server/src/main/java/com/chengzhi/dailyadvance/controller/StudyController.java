package com.chengzhi.dailyadvance.controller;

import com.chengzhi.dailyadvance.dto.CompleteRequest;
import com.chengzhi.dailyadvance.dto.Result;
import com.chengzhi.dailyadvance.dto.TodayVO;
import com.chengzhi.dailyadvance.entity.StudyCard;
import com.chengzhi.dailyadvance.service.StudyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@SuppressWarnings("unused")
@RestController
@RequestMapping("/api")
public class StudyController {

    @Autowired
    private StudyService studyService;

    @GetMapping("/today")
    public Result<TodayVO> today(@RequestParam(required = false, defaultValue = "DS") String subject) {
        return Result.ok(studyService.getToday(subject));
    }

    @PostMapping("/today/complete")
    public Result<TodayVO> complete(@RequestBody CompleteRequest request) {
        String subject = studyService.complete(request);
        return Result.ok(studyService.getToday(subject));
    }

    /** 改了每日任务量后调用：按新配额重排今天未完成的任务 */
    @PostMapping("/today/refresh")
    public Result<TodayVO> refresh(@RequestParam(required = false, defaultValue = "DS") String subject) {
        studyService.refreshToday(subject);
        return Result.ok(studyService.getToday(subject));
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats(@RequestParam(required = false, defaultValue = "DS") String subject) {
        return Result.ok(studyService.getStats(subject));
    }

    @GetMapping("/cards")
    public Result<List<StudyCard>> cards(@RequestParam(required = false) String subject,
                                         @RequestParam(required = false) String category,
                                         @RequestParam(required = false) Long chapterId) {
        return Result.ok(studyService.listCards(subject, category, chapterId));
    }

    /** 某天某科的学习详情，供进度页点日历格子 */
    @GetMapping("/day")
    public Result<Map<String, Object>> day(@RequestParam(required = false, defaultValue = "DS") String subject,
                                           @RequestParam String date) {
        return Result.ok(studyService.getDayDetail(subject, java.time.LocalDate.parse(date)));
    }

    @PostMapping("/cards")
    public Result<Long> createCard(@RequestBody StudyCard card) {
        return Result.ok(studyService.createCard(card));
    }
}
