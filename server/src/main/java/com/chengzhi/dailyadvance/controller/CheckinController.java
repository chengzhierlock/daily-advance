package com.chengzhi.dailyadvance.controller;

import com.chengzhi.dailyadvance.dto.Result;
import com.chengzhi.dailyadvance.entity.Checkin;
import com.chengzhi.dailyadvance.service.StudyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/checkin")
public class CheckinController {

    @Autowired
    private StudyService studyService;

    @GetMapping("/calendar")
    public Result<List<Checkin>> calendar(@RequestParam(required = false, defaultValue = "408") String subject,
                                          @RequestParam int year, @RequestParam int month) {
        return Result.ok(studyService.getCalendar(subject, year, month));
    }
}
