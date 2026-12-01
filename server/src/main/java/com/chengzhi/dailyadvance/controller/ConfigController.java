package com.chengzhi.dailyadvance.controller;

import com.chengzhi.dailyadvance.dto.Result;
import com.chengzhi.dailyadvance.entity.SubjectConfig;
import com.chengzhi.dailyadvance.service.StudyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 科目配额配置：每日新学数等，前端设置面板读写这里。
 */
@RestController
@RequestMapping("/api/config")
public class ConfigController {

    @Autowired
    private StudyService studyService;

    /** 六科配额清单 */
    @GetMapping
    public Result<List<SubjectConfig>> list() {
        return Result.ok(studyService.getSubjectConfigs());
    }

    /** 更新某一科的配额（只改 daily_new / max_review / practice_count） */
    @PutMapping
    public Result<List<SubjectConfig>> update(@RequestBody SubjectConfig config) {
        studyService.updateSubjectConfig(config);
        return Result.ok(studyService.getSubjectConfigs());
    }
}
