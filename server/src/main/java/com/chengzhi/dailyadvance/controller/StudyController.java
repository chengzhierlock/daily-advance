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

@RestController
@RequestMapping("/api")
public class StudyController {

    @Autowired
    private StudyService studyService;

    @GetMapping("/today")
    public Result<TodayVO> today() {
        return Result.ok(studyService.getToday());
    }

    @PostMapping("/today/complete")
    public Result<TodayVO> complete(@RequestBody CompleteRequest request) {
        studyService.complete(request.getTaskId(), request.getResult());
        return Result.ok(studyService.getToday());
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        return Result.ok(studyService.getStats());
    }

    @GetMapping("/cards")
    public Result<List<StudyCard>> cards(@RequestParam(required = false) String subject,
                                         @RequestParam(required = false) String category) {
        return Result.ok(studyService.listCards(subject, category));
    }

    @PostMapping("/cards")
    public Result<Long> createCard(@RequestBody StudyCard card) {
        return Result.ok(studyService.createCard(card));
    }
}
