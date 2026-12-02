package com.chengzhi.dailyadvance.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chengzhi.dailyadvance.dto.AiAskRequest;
import com.chengzhi.dailyadvance.dto.AiAskVO;
import com.chengzhi.dailyadvance.dto.AiGradeRequest;
import com.chengzhi.dailyadvance.dto.AiGradeVO;
import com.chengzhi.dailyadvance.entity.AiReview;
import com.chengzhi.dailyadvance.entity.DailyTask;
import com.chengzhi.dailyadvance.entity.StudyCard;
import com.chengzhi.dailyadvance.mapper.AiReviewMapper;
import com.chengzhi.dailyadvance.mapper.DailyTaskMapper;
import com.chengzhi.dailyadvance.mapper.StudyCardMapper;
import com.chengzhi.dailyadvance.service.AiService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DeepSeek AI 服务：主观题判分 + 辅助理解。
 * 使用 JDK 17 内置 HttpClient，不引入额外依赖。
 * API Key 只从环境变量 DEEPSEEK_API_KEY 读取，永不入库、不写配置文件。
 */
@Service
public class AiServiceImpl implements AiService {

    private static final Logger log = LoggerFactory.getLogger(AiServiceImpl.class);

    /** DeepSeek OpenAI 兼容端点（官方文档 2026-12） */
    @Value("${ai.deepseek.base-url:https://api.deepseek.com}")
    private String baseUrl;

    /** deepseek-flash：当前推荐的高性价比模型；旧名 deepseek-chat 已弃用 */
    @Value("${ai.deepseek.model:deepseek-flash}")
    private String model;

    @Value("${ai.deepseek.timeout-seconds:90}")
    private int timeoutSeconds;

    @Autowired private StudyCardMapper cardMapper;
    @Autowired private DailyTaskMapper taskMapper;
    @Autowired private AiReviewMapper reviewMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private String apiKey() {
        String key = System.getenv("DEEPSEEK_API_KEY");
        return (key == null || key.isBlank()) ? null : key.trim();
    }

    @Override
    public Map<String, Object> status() {
        Map<String, Object> m = new HashMap<>();
        boolean ok = apiKey() != null;
        m.put("available", ok);
        m.put("model", model);
        m.put("provider", "DeepSeek");
        m.put("message", ok ? "AI 已就绪" : "未配置环境变量 DEEPSEEK_API_KEY，AI 功能不可用");
        return m;
    }

    @Override
    public AiGradeVO grade(AiGradeRequest request) {
        String key = apiKey();
        if (key == null) {
            return AiGradeVO.unavailable("未配置环境变量 DEEPSEEK_API_KEY");
        }
        if (request.getTaskId() == null) {
            return AiGradeVO.unavailable("缺少 taskId");
        }
        if (request.getUserAnswer() == null || request.getUserAnswer().isBlank()) {
            return AiGradeVO.unavailable("请先写下你的答案");
        }

        DailyTask task = taskMapper.selectById(request.getTaskId());
        if (task == null) {
            return AiGradeVO.unavailable("任务不存在");
        }
        StudyCard card = cardMapper.selectById(task.getCardId());
        if (card == null) {
            return AiGradeVO.unavailable("卡片不存在");
        }

        String system = """
                你是考研 408 的阅卷老师，按得分点给分，评分严格、客观。
                按以下规则执行：
                1. 先把参考答案拆成若干得分点，得分点是一个有实质内容的知识点，不是孤立的术语。
                2. 学生只罗列名词、没有对名词作任何说明的，该得分点记 0 分，不得因为"提到了"就算对。
                3. 语义正确即得分，措辞不同不扣分；但概念混淆、条件遗漏、因果说反的，该点不得分并写入 missedPoints。
                4. 计算题核对数值与单位，算法题核对时间/空间复杂度与关键步骤，缺一项都要扣分。
                5. 评分基准：全部得分点表述准确 90-100；缺一个次要得分点 75-89；缺关键得分点或只有名词堆砌 40-59；方向错误或几乎空白 0-39。
                6. 不要因为答案字数多就给高分，也不要因为没用教材原话就扣分。
                只输出 JSON，不要输出任何解释性文字、不要 markdown 代码块。格式如下：
                {
                  "score": 85,
                  "verdict": "RIGHT",
                  "comment": "总体评价，一到两句话，指出这份答案在考场上大概能拿几分",
                  "hitPoints": ["答对的得分点，写清楚答到了什么"],
                  "missedPoints": ["遗漏或答错的得分点，写清楚缺什么"],
                  "suggestion": "针对性的复习建议"
                }
                verdict 规则：score>=80 为 RIGHT；60<=score<80 为 HARD；score<60 为 WRONG。
                score 必须是 0-100 的整数。
                """;

        String user = "题目：\n" + card.getQuestion()
                + "\n\n参考答案：\n" + card.getAnswer()
                + "\n\n学生作答：\n" + request.getUserAnswer()
                + "\n\n请按系统要求输出判分 JSON。";

        String raw;
        try {
            raw = callDeepSeek(key, system, user, false);
        } catch (Exception e) {
            log.error("AI 判分调用失败", e);
            return AiGradeVO.unavailable("AI 调用失败：" + e.getMessage());
        }

        AiGradeVO vo = parseGrade(raw);
        vo.setModel(model);
        vo.setAvailable(true);

        // 判分记录落库（不标记任务完成，用户看完结果再自行决定）
        try {
            AiReview review = new AiReview();
            review.setTaskId(task.getId());
            review.setCardId(card.getId());
            review.setSubject(task.getSubject());
            review.setUserAnswer(request.getUserAnswer());
            review.setReferenceAnswer(card.getAnswer());
            review.setScore(vo.getScore());
            review.setVerdict(vo.getVerdict());
            review.setFeedback(objectMapper.writeValueAsString(vo));
            review.setModel(model);
            reviewMapper.insert(review);
            vo.setReviewId(review.getId());
        } catch (Exception e) {
            log.warn("AI 判分记录落库失败（不影响判分结果）", e);
        }
        return vo;
    }

    @Override
    public AiAskVO ask(AiAskRequest request) {
        String key = apiKey();
        if (key == null) {
            return AiAskVO.unavailable("未配置环境变量 DEEPSEEK_API_KEY");
        }
        if (request.getQuestion() == null || request.getQuestion().isBlank()) {
            return AiAskVO.unavailable("请输入你的问题");
        }

        String context = request.getContext();
        if ((context == null || context.isBlank()) && request.getCardId() != null) {
            StudyCard card = cardMapper.selectById(request.getCardId());
            if (card != null) {
                context = "题目：" + card.getQuestion() + "\n参考答案：" + card.getAnswer();
            }
        }

        String system = """
                你是考研辅导老师，擅长把复杂知识点讲清楚。
                回答要求：用中文、条理清晰、简明扼要；必要时用类比帮助理解；
                如果题目有易错点，主动指出。不要输出与问题无关的内容。
                回答用 Markdown 格式（可以用列表、加粗）。
                """;

        String user = (context == null || context.isBlank() ? "" : "学习上下文：\n" + context + "\n\n")
                + "我的问题：" + request.getQuestion();

        String raw;
        try {
            raw = callDeepSeek(key, system, user, false);
        } catch (Exception e) {
            log.error("AI 问答调用失败", e);
            return AiAskVO.unavailable("AI 调用失败：" + e.getMessage());
        }

        AiAskVO vo = new AiAskVO();
        vo.setAvailable(true);
        vo.setAnswer(raw);
        vo.setModel(model);
        return vo;
    }

    /** 调用 DeepSeek /chat/completions，返回 message.content */
    private String callDeepSeek(String key, String system, String user, boolean thinking) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("stream", false);
        body.put("temperature", 0.3);
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", system));
        messages.add(Map.of("role", "user", "content", user));
        body.put("messages", messages);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl.replaceAll("/$", "") + "/chat/completions"))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + key)
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new IllegalStateException("DeepSeek HTTP " + resp.statusCode()
                    + ": " + abbreviate(resp.body(), 200));
        }
        JsonNode root = objectMapper.readTree(resp.body());
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (content.isMissingNode() || content.isNull() || content.asText().isBlank()) {
            // 思考模型可能把内容放在 reasoning_content
            content = root.path("choices").path(0).path("message").path("reasoning_content");
        }
        if (content.isMissingNode() || content.isNull()) {
            throw new IllegalStateException("DeepSeek 返回内容为空");
        }
        return content.asText();
    }

    /** 解析判分 JSON，兼容 ```json 包裹 */
    private AiGradeVO parseGrade(String raw) {
        String text = raw.trim();
        if (text.startsWith("```")) {
            int first = text.indexOf('\n');
            int last = text.lastIndexOf("```");
            if (first > 0 && last > first) {
                text = text.substring(first + 1, last).trim();
            }
        }
        AiGradeVO vo;
        try {
            JsonNode j = objectMapper.readTree(text);
            vo = new AiGradeVO();
            int score = j.path("score").asInt(0);
            vo.setScore(Math.max(0, Math.min(100, score)));
            String verdict = j.path("verdict").asText("HARD").toUpperCase();
            vo.setVerdict(verdict.matches("RIGHT|HARD|WRONG") ? verdict : fallbackVerdict(score));
            vo.setComment(j.path("comment").asText(""));
            vo.setHitPoints(toStringList(j.path("hitPoints")));
            vo.setMissedPoints(toStringList(j.path("missedPoints")));
            vo.setSuggestion(j.path("suggestion").asText(""));
            return vo;
        } catch (Exception e) {
            log.warn("AI 判分 JSON 解析失败，使用文本兜底: {}", abbreviate(raw, 200));
            vo = new AiGradeVO();
            vo.setScore(60);
            vo.setVerdict("HARD");
            vo.setComment("AI 返回格式异常，请自行核对参考答案。");
            vo.setMissedPoints(List.of(abbreviate(raw, 300)));
            return vo;
        }
    }

    private String fallbackVerdict(int score) {
        return score >= 80 ? "RIGHT" : (score >= 60 ? "HARD" : "WRONG");
    }

    private List<String> toStringList(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node != null && node.isArray()) {
            node.forEach(n -> list.add(n.asText()));
        }
        return list;
    }

    private String abbreviate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
