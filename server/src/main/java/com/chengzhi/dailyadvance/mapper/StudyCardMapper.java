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
