package com.byebye0316.business.edu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.byebye0316.business.edu.persist.entity.EduPaper;
import com.byebye0316.business.edu.persist.entity.EduQuestion;
import com.byebye0316.business.edu.persist.mapper.EduPaperMapper;
import com.byebye0316.business.edu.persist.mapper.EduQuestionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.MimeTypeUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** AI 试卷解析：题目结构化后逐条入库 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EduPaperParser {

    private static final String SYSTEM_PROMPT = """
            你是试卷解析助手。请把用户提供的试卷解析为严格 JSON，不要输出 Markdown 代码块或解释文字。
            逐题解析，题干、选项、答案、解题思路、知识点、难度都必须来自试卷原文；
            原文没有的信息用 null 或空数组，禁止编造。
            """;

    private static final String USER_PROMPT = """
            请解析这份试卷，返回如下 JSON 结构：
            {
              "title": "试卷名称",
              "totalScore": 120,
              "questions": [
                {
                  "questionNo": 1,
                  "section": "一、选择题",
                  "questionType": "选择题",
                  "score": 3,
                  "stem": "题干原文，保留公式与选项标号",
                  "options": [{"key": "A", "text": "选项内容"}],
                  "answer": "B",
                  "analysis": "解题思路",
                  "knowledgePoints": ["一次函数", "函数性质"],
                  "difficulty": "基础"
                }
              ]
            }
            difficulty 只能是 基础/中等/困难 之一；如需保留原文表述，放入 questionType。
            """;

    private final ObjectProvider<ChatClient.Builder> chatClientBuilder;
    private final EduPaperMapper paperMapper;
    private final EduQuestionMapper questionMapper;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    @Async("paperParseExecutor")
    public void parseAsync(String paperId, byte[] bytes, String contentType, String sourceText) {
        EduPaper paper = paperMapper.selectById(paperId);
        if (paper == null) {
            return;
        }
        try {
            ChatClient.Builder builder = chatClientBuilder.getIfAvailable();
            if (builder == null) {
                throw new IllegalStateException("未配置 AI 模型，请检查 ai.api-key 配置");
            }

            String content = builder.build()
                                    .prompt()
                                    .system(SYSTEM_PROMPT)
                                    .user(user -> {
                                        user.text(USER_PROMPT + "\n\n试卷名称：" + paper.getTitle());
                                        if (StringUtils.hasText(sourceText)) {
                                            user.text("\n\n试卷文本：\n" + sourceText);
                                        }
                                        if (bytes != null && bytes.length > 0
                                            && contentType != null && contentType.startsWith("image/")) {
                                            user.media(Media.builder()
                                                            .mimeType(MimeTypeUtils.parseMimeType(contentType))
                                                            .data(new ByteArrayResource(bytes))
                                                            .build());
                                        }
                                    })
                                    .call()
                                    .content();

            JsonNode root = objectMapper.readTree(unwrapJson(content));
            JsonNode questionsNode = root.path("questions");
            if (!questionsNode.isArray() || questionsNode.isEmpty()) {
                throw new IllegalStateException("AI 未解析出题目，请换用更清晰的试卷图片或文本");
            }

            List<EduQuestion> questions = new ArrayList<>();
            for (JsonNode node : questionsNode) {
                EduQuestion question = toQuestion(node, paperId, questions.size() + 1);
                if (question != null) {
                    questions.add(question);
                }
            }
            if (questions.isEmpty()) {
                throw new IllegalStateException("AI 未返回有效题目");
            }

            String title = text(root, "title");
            if (StringUtils.hasText(title)) {
                paper.setTitle(title);
            }
            BigDecimal totalScore = decimalOf(root.get("totalScore"));
            if (totalScore != null) {
                paper.setTotalScore(totalScore);
            }
            paper.setQuestionCount(questions.size());
            paper.setStatus(1);
            paper.setErrorMessage(null);

            transactionTemplate.executeWithoutResult(status -> {
                questionMapper.delete(new LambdaQueryWrapper<EduQuestion>()
                                              .eq(EduQuestion::getPaperId, paperId));
                questions.forEach(questionMapper::insert);
                paperMapper.updateById(paper);
            });
        } catch (Exception exception) {
            log.error("试卷解析失败: paperId={}", paperId, exception);
            EduPaper failed = new EduPaper();
            failed.setId(paperId);
            failed.setStatus(2);
            failed.setErrorMessage(StringUtils.truncate(
                    exception.getMessage() == null ? "解析失败" : exception.getMessage(), 500));
            paperMapper.updateById(failed);
        }
    }

    private EduQuestion toQuestion(JsonNode node, String paperId, int fallbackNo) {
        String stem = text(node, "stem");
        if (!StringUtils.hasText(stem)) {
            return null;
        }
        JsonNode noNode = node.get("questionNo");
        EduQuestion question = new EduQuestion();
        question.setPaperId(paperId);
        question.setQuestionNo(noNode != null && noNode.isNumber() ? noNode.intValue() : fallbackNo);
        question.setSection(text(node, "section"));
        question.setQuestionType(text(node, "questionType"));
        question.setScore(decimalOf(node.get("score")));
        question.setStem(stem);
        question.setAnswer(textOrJoin(node, "answer"));
        question.setAnalysis(textOrJoin(node, "analysis"));
        question.setDifficulty(normalizeDifficulty(text(node, "difficulty")));

        JsonNode optionsNode = node.get("options");
        if (optionsNode != null && optionsNode.isArray()) {
            List<Map<String, String>> options = new ArrayList<>();
            for (JsonNode option : optionsNode) {
                options.add(Map.of(
                        "key", defaultString(text(option, "key")),
                        "text", defaultString(text(option, "text"))));
            }
            writeJson(question, "optionsJson", options);
        } else if (optionsNode != null && optionsNode.isObject()) {
            List<Map<String, String>> options = new ArrayList<>();
            optionsNode.properties().forEach(entry -> options.add(Map.of(
                    "key", entry.getKey(),
                    "text", entry.getValue().asText(""))));
            writeJson(question, "optionsJson", options);
        }

        JsonNode knowledgeNode = node.get("knowledgePoints");
        if (knowledgeNode != null && knowledgeNode.isArray()) {
            List<String> points = new ArrayList<>();
            knowledgeNode.forEach(point -> {
                String value = point.isTextual() ? point.asText() : text(point, "name");
                if (StringUtils.hasText(value)) {
                    points.add(value);
                }
            });
            writeJson(question, "knowledgeJson", points);
        } else if (knowledgeNode != null && knowledgeNode.isTextual()) {
            List<String> points = new ArrayList<>();
            for (String point : knowledgeNode.asText().split("[,，、;；]")) {
                if (StringUtils.hasText(point)) {
                    points.add(point.trim());
                }
            }
            writeJson(question, "knowledgeJson", points);
        }
        return question;
    }

    private void writeJson(EduQuestion question, String field, Object value) {
        try {
            if ("optionsJson".equals(field)) {
                question.setOptionsJson(objectMapper.writeValueAsString(value));
            } else {
                question.setKnowledgeJson(objectMapper.writeValueAsString(value));
            }
        } catch (Exception exception) {
            log.warn("题目 JSON 字段序列化失败: {}", field, exception);
        }
    }

    private String normalizeDifficulty(String difficulty) {
        if (!StringUtils.hasText(difficulty)) {
            return null;
        }
        return switch (difficulty) {
            case "简单", "容易" -> "基础";
            case "一般", "适中", "中等" -> "中等";
            case "较难", "困难", "难题" -> "困难";
            default -> difficulty;
        };
    }

    private String unwrapJson(String content) {
        String value = content == null ? "" : content.trim();
        if (value.startsWith("```")) {
            value = value.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "");
        }
        int start = value.indexOf('{');
        int end = value.lastIndexOf('}');
        return start >= 0 && end > start ? value.substring(start, end + 1) : value;
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        return value != null && value.isValueNode() && !value.isNull() ? value.asText() : null;
    }

    /** 文本或数组答案统一拼接为字符串 */
    private String textOrJoin(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isArray()) {
            List<String> parts = new ArrayList<>();
            value.forEach(item -> {
                if (item.isValueNode() && !item.isNull()) {
                    parts.add(item.asText());
                }
            });
            return parts.isEmpty() ? null : String.join(", ", parts);
        }
        return value.isValueNode() ? value.asText() : null;
    }

    private BigDecimal decimalOf(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isNumber()) {
            return value.decimalValue();
        }
        if (value.isTextual()) {
            try {
                return new BigDecimal(value.asText().replaceAll("[^0-9.]", ""));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }
}
