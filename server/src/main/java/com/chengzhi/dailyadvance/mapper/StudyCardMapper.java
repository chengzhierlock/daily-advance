package com.chengzhi.dailyadvance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengzhi.dailyadvance.entity.StudyCard;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StudyCardMapper extends BaseMapper<StudyCard> {

    @Select("SELECT * FROM study_card WHERE status = 1 AND subject = #{subject} " +
            "AND id NOT IN (SELECT card_id FROM card_progress) " +
            "ORDER BY sort_order LIMIT #{limit}")
    List<StudyCard> selectNewCards(@Param("subject") String subject, @Param("limit") int limit);

    /** 统计某科卡片数 */
    @Select("SELECT COUNT(*) FROM study_card WHERE status = 1 AND subject = #{subject}")
    Long countBySubject(@Param("subject") String subject);

    /** 三科各自卡片数，用于科目切换器角标 */
    @Select("SELECT subject, COUNT(*) AS cnt FROM study_card WHERE status = 1 GROUP BY subject")
    List<java.util.Map<String, Object>> countGroupBySubject();
}
