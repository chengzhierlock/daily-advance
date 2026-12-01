package com.chengzhi.dailyadvance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengzhi.dailyadvance.dto.TodayVO;
import com.chengzhi.dailyadvance.entity.DailyTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface DailyTaskMapper extends BaseMapper<DailyTask> {

    @Select("SELECT COUNT(*) FROM daily_task WHERE task_date = #{today}")
    Long countByDate(@Param("today") LocalDate today);

    @Select("SELECT t.id AS task_id, t.card_id AS card_id, t.task_type AS task_type, " +
            "t.status AS status, t.result AS result, " +
            "c.subject, c.category, c.chapter, c.card_type AS card_type, " +
            "c.question, c.answer, CAST(c.options AS CHAR) AS options " +
            "FROM daily_task t INNER JOIN study_card c ON c.id = t.card_id " +
            "WHERE t.task_date = #{today} " +
            "ORDER BY FIELD(t.task_type, 'REVIEW', 'NEW', 'PRACTICE'), t.id")
    List<TodayVO.TaskVO> selectTodayTasks(@Param("today") LocalDate today);

    @Select("SELECT COUNT(*) FROM daily_task WHERE task_date = #{today} " +
            "AND task_type IN ('REVIEW', 'NEW') AND status = 'PENDING'")
    Long countPendingRequired(@Param("today") LocalDate today);

    @Select("SELECT COUNT(*) FROM daily_task WHERE task_date = #{today} " +
            "AND task_type = #{type} AND status = 'DONE'")
    Long countDoneByType(@Param("today") LocalDate today, @Param("type") String type);
}
