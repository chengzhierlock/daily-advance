package com.chengzhi.dailyadvance.controller;

import com.chengzhi.dailyadvance.dto.AiAskRequest;
import com.chengzhi.dailyadvance.dto.AiAskVO;
import com.chengzhi.dailyadvance.dto.AiGradeRequest;
import com.chengzhi.dailyadvance.dto.AiGradeVO;
import com.chengzhi.dailyadvance.dto.Result;
import com.chengzhi.dailyadvance.service.AiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    @Autowired
    private AiService aiService;

    /** 前端进入页面时探测 AI 是否可用 */
    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        return Result.ok(aiService.status());
    }

    /** 主观题 AI 判分 */
    @PostMapping("/grade")
    public Result<AiGradeVO> grade(@RequestBody AiGradeRequest request) {
        return Result.ok(aiService.grade(request));
    }

    /** 辅助理解：讲解 / 追问 */
    @PostMapping("/ask")
    public Result<AiAskVO> ask(@RequestBody AiAskRequest request) {
        return Result.ok(aiService.ask(request));
    }
}
