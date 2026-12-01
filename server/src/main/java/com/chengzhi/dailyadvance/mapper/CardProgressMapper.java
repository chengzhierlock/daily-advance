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

    @Select("SELECT p.* FROM card_progress p " +
            "INNER JOIN study_card c ON c.id = p.card_id AND c.status = 1 " +
            "WHERE p.next_review_at <= #{today} " +
            "ORDER BY p.next_review_at LIMIT #{limit}")
    List<CardProgress> selectDue(@Param("today") LocalDate today, @Param("limit") int limit);

    @Select("SELECT p.* FROM card_progress p " +
            "INNER JOIN study_card c ON c.id = p.card_id AND c.status = 1 " +
            "WHERE p.familiarity >= 2 " +
            "ORDER BY RAND() LIMIT #{limit}")
    List<CardProgress> selectFamiliar(@Param("limit") int limit);

    @Select("SELECT * FROM card_progress WHERE card_id = #{cardId}")
    CardProgress selectByCardId(@Param("cardId") Long cardId);
}
