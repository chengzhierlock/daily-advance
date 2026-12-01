package com.chengzhi.dailyadvance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengzhi.dailyadvance.dto.TodayVO;
import com.chengzhi.dailyadvance.entity.DailyTask;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface DailyTaskMapper extends BaseMapper<DailyTask> {

    @Select("SELECT COUNT(*) FROM daily_task WHERE task_date = #{today} AND subject = #{subject}")
    Long countByDate(@Param("today") LocalDate today, @Param("subject") String subject);

    /** 只删今天还没做的任务（已完成的保留），配合每日任务量调整后重排 */
    @Delete("DELETE FROM daily_task WHERE task_date = #{today} AND subject = #{subject} AND status = 'PENDING'")
    int deletePending(@Param("today") LocalDate today, @Param("subject") String subject);

    @Select("SELECT t.id AS task_id, t.card_id AS card_id, t.task_type AS task_type, " +
            "t.status AS status, t.result AS result, " +
            "t.user_answer AS userAnswer, t.ai_score AS aiScore, t.ai_feedback AS aiFeedback, " +
            "c.subject, c.category, c.chapter, c.card_type AS cardType, " +
            "c.question, c.answer, CAST(c.options AS CHAR) AS options " +
            "FROM daily_task t INNER JOIN study_card c ON c.id = t.card_id " +
            "WHERE t.task_date = #{today} AND t.subject = #{subject} " +
            "ORDER BY FIELD(t.task_type, 'REVIEW', 'NEW', 'PRACTICE'), t.id")
    List<TodayVO.TaskVO> selectTodayTasks(@Param("today") LocalDate today, @Param("subject") String subject);

    @Select("SELECT COUNT(*) FROM daily_task WHERE task_date = #{today} AND subject = #{subject} " +
            "AND task_type IN ('REVIEW', 'NEW') AND status = 'PENDING'")
    Long countPendingRequired(@Param("today") LocalDate today, @Param("subject") String subject);

    @Select("SELECT COUNT(*) FROM daily_task WHERE task_date = #{today} AND subject = #{subject} " +
            "AND task_type = #{type} AND status = 'DONE'")
    Long countDoneByType(@Param("today") LocalDate today, @Param("subject") String subject, @Param("type") String type);

    /** 保存用户作答 + AI 判分结果 */
    @Update("UPDATE daily_task SET user_answer = #{userAnswer}, ai_score = #{aiScore}, " +
            "ai_feedback = #{aiFeedback}, result = #{result} WHERE id = #{taskId}")
    int updateAiResult(@Param("taskId") Long taskId, @Param("userAnswer") String userAnswer,
                       @Param("aiScore") Integer aiScore, @Param("aiFeedback") String aiFeedback,
                       @Param("result") String result);
}
