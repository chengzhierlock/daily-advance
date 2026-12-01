package com.chengzhi.dailyadvance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengzhi.dailyadvance.entity.StudyCard;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StudyCardMapper extends BaseMapper<StudyCard> {

    @Select("SELECT * FROM study_card WHERE status = 1 " +
            "AND id NOT IN (SELECT card_id FROM card_progress) " +
            "ORDER BY FIELD(subject, '408', 'MATH', 'POLITICS'), sort_order LIMIT #{limit}")
    List<StudyCard> selectNewCards(@Param("limit") int limit);
}
