package com.chengzhi.dailyadvance.controller;

import com.chengzhi.dailyadvance.dto.ChapterVO;
import com.chengzhi.dailyadvance.dto.Result;
import com.chengzhi.dailyadvance.service.StudyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chapters")
public class ChapterController {

    @Autowired
    private StudyService studyService;

    /** 章节树（带进度），按科目 */
    @GetMapping
    public Result<List<ChapterVO>> chapters(@RequestParam(required = false, defaultValue = "408") String subject) {
        return Result.ok(studyService.getChapters(subject));
    }
}
