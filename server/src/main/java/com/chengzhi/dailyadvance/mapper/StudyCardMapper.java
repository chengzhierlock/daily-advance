package com.chengzhi.dailyadvance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengzhi.dailyadvance.entity.StudyCard;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StudyCardMapper extends BaseMapper<StudyCard> {

    /**
     * 按章节顺序取新学卡：只从指定章取、只取 KNOWLEDGE 知识点、排除已学过的。
     * 这是"按章推进、先过知识"的核心查询。
     */
    @Select("SELECT * FROM study_card WHERE status = 1 AND card_type = 'KNOWLEDGE' " +
            "AND chapter_id = #{chapterId} " +
            "AND id NOT IN (SELECT card_id FROM card_progress) " +
            "ORDER BY sort_order LIMIT #{limit}")
    List<StudyCard> selectNewCardsByChapter(@Param("chapterId") Long chapterId, @Param("limit") int limit);

    /**
     * 取练习题：只出「该章知识点已全部学完」的章节的题，按章序 + 章内顺序。
     * 已做过的（card_progress 有记录）不再出；跨章取，保证知识点学完就能练。
     */
    @Select("SELECT q.* FROM study_card q " +
            "INNER JOIN chapter ch ON ch.id = q.chapter_id " +
            "WHERE q.status = 1 AND q.card_type = 'QUESTION' AND ch.subject = #{subject} " +
            "AND q.id NOT IN (SELECT card_id FROM card_progress) " +
            "AND NOT EXISTS (" +
            "  SELECT 1 FROM study_card k WHERE k.chapter_id = q.chapter_id " +
            "  AND k.status = 1 AND k.card_type = 'KNOWLEDGE' " +
            "  AND k.id NOT IN (SELECT card_id FROM card_progress)" +
            ") " +
            "ORDER BY ch.sort_order, q.sort_order LIMIT #{limit}")
    List<StudyCard> selectPracticeCards(@Param("subject") String subject, @Param("limit") int limit);

    /** 按科目统计卡片数 */
    @Select("SELECT COUNT(*) FROM study_card WHERE status = 1 AND subject = #{subject}")
    Long countBySubject(@Param("subject") String subject);

    /** 按科目统计知识点数（不含题目） */
    @Select("SELECT COUNT(*) FROM study_card WHERE status = 1 AND subject = #{subject} AND card_type = 'KNOWLEDGE'")
    Long countKnowledgeBySubject(@Param("subject") String subject);

    /** 三科各自卡片数，用于科目切换器角标 */
    @Select("SELECT subject, COUNT(*) AS cnt FROM study_card WHERE status = 1 GROUP BY subject")
    List<Map<String, Object>> countGroupBySubject();
}
