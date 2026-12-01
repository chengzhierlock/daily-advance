package com.chengzhi.dailyadvance.service;

import com.chengzhi.dailyadvance.dto.AiAskRequest;
import com.chengzhi.dailyadvance.dto.AiAskVO;
import com.chengzhi.dailyadvance.dto.AiGradeRequest;
import com.chengzhi.dailyadvance.dto.AiGradeVO;

import java.util.Map;

public interface AiService {

    /** 是否配置了 API Key */
    Map<String, Object> status();

    /** 主观题判分 */
    AiGradeVO grade(AiGradeRequest request);

    /** 辅助理解：讲解 / 追问 */
    AiAskVO ask(AiAskRequest request);
}
