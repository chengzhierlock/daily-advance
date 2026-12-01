package com.chengzhi.dailyadvance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengzhi.dailyadvance.entity.CardProgress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface CardProgressMapper extends BaseMapper<CardProgress> {

    /** 该科到期复习（通过 study_card.subject 过滤） */
    @Select("SELECT p.* FROM card_progress p " +
            "INNER JOIN study_card c ON c.id = p.card_id AND c.status = 1 AND c.subject = #{subject} " +
            "WHERE p.next_review_at <= #{today} " +
            "ORDER BY p.next_review_at LIMIT #{limit}")
    List<CardProgress> selectDue(@Param("today") LocalDate today, @Param("subject") String subject,
                                 @Param("limit") int limit);

    /** 该科随机练习（熟悉度≥2） */
    @Select("SELECT p.* FROM card_progress p " +
            "INNER JOIN study_card c ON c.id = p.card_id AND c.status = 1 AND c.subject = #{subject} " +
            "WHERE p.familiarity >= 2 " +
            "ORDER BY RAND() LIMIT #{limit}")
    List<CardProgress> selectFamiliar(@Param("subject") String subject, @Param("limit") int limit);

    @Select("SELECT * FROM card_progress WHERE card_id = #{cardId}")
    CardProgress selectByCardId(@Param("cardId") Long cardId);

    /** 该科已学 / 已掌握数量 */
    @Select("SELECT COUNT(*) FROM card_progress p INNER JOIN study_card c ON c.id = p.card_id " +
            "WHERE c.subject = #{subject}")
    Long countLearnedBySubject(@Param("subject") String subject);

    @Select("SELECT COUNT(*) FROM card_progress p INNER JOIN study_card c ON c.id = p.card_id " +
            "WHERE c.subject = #{subject} AND p.familiarity >= 4")
    Long countMasteredBySubject(@Param("subject") String subject);
}
