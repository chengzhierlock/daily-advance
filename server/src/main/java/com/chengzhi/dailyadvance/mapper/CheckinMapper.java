package com.chengzhi.dailyadvance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengzhi.dailyadvance.entity.Checkin;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface CheckinMapper extends BaseMapper<Checkin> {

    /** 某科某天是否打卡 */
    @Select("SELECT * FROM checkin WHERE checkin_date = #{date} AND subject = #{subject}")
    Checkin selectByDate(@Param("date") LocalDate date, @Param("subject") String subject);

    /** 某科最近一次打卡（取连续天数） */
    @Select("SELECT * FROM checkin WHERE subject = #{subject} ORDER BY checkin_date DESC LIMIT 1")
    Checkin selectLatestBySubject(@Param("subject") String subject);

    /** 某科某月打卡记录 */
    @Select("SELECT * FROM checkin WHERE subject = #{subject} AND checkin_date BETWEEN #{start} AND #{end} " +
            "ORDER BY checkin_date")
    List<Checkin> selectByMonth(@Param("subject") String subject,
                                @Param("start") LocalDate start, @Param("end") LocalDate end);
}
