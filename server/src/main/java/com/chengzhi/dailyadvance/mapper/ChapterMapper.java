package com.chengzhi.dailyadvance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengzhi.dailyadvance.dto.ChapterVO;
import com.chengzhi.dailyadvance.entity.Chapter;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChapterMapper extends BaseMapper<Chapter> {

    /**
     * 章节树 + 每章进度（总知识点数 / 已学数 / 已掌握数）
     * 只统计 KNOWLEDGE 卡（用户当前只要知识点，题目后置）
     */
    @Select("SELECT ch.id AS chapterId, ch.subject, ch.category, ch.chapter_no AS chapterNo, " +
            "ch.name, ch.sort_order AS sortOrder, " +
            "(SELECT COUNT(*) FROM study_card sc WHERE sc.chapter_id = ch.id " +
            "   AND sc.status = 1 AND sc.card_type = 'KNOWLEDGE') AS total, " +
            "(SELECT COUNT(*) FROM study_card sc INNER JOIN card_progress p ON p.card_id = sc.id " +
            "   WHERE sc.chapter_id = ch.id AND sc.status = 1 AND sc.card_type = 'KNOWLEDGE') AS learned, " +
            "(SELECT COUNT(*) FROM study_card sc INNER JOIN card_progress p ON p.card_id = sc.id " +
            "   WHERE sc.chapter_id = ch.id AND sc.status = 1 AND sc.card_type = 'KNOWLEDGE' " +
            "   AND p.familiarity >= 4) AS mastered " +
            "FROM chapter ch WHERE ch.subject = #{subject} AND ch.status = 1 " +
            "ORDER BY ch.sort_order")
    List<ChapterVO> selectChapterTree(@Param("subject") String subject);

    /** 当前章：科目内第一个还有知识点没学完的章节 */
    @Select("SELECT ch.* FROM chapter ch " +
            "WHERE ch.subject = #{subject} AND ch.status = 1 " +
            "AND (SELECT COUNT(*) FROM study_card sc WHERE sc.chapter_id = ch.id " +
            "     AND sc.status = 1 AND sc.card_type = 'KNOWLEDGE') > 0 " +
            "AND (SELECT COUNT(*) FROM study_card sc WHERE sc.chapter_id = ch.id " +
            "     AND sc.status = 1 AND sc.card_type = 'KNOWLEDGE' " +
            "     AND sc.id NOT IN (SELECT card_id FROM card_progress)) > 0 " +
            "ORDER BY ch.sort_order LIMIT 1")
    Chapter selectCurrentChapter(@Param("subject") String subject);
}
