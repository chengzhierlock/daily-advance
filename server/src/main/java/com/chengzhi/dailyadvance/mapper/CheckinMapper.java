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

    @Select("SELECT * FROM checkin WHERE checkin_date = #{date}")
    Checkin selectByDate(@Param("date") LocalDate date);

    @Select("SELECT * FROM checkin WHERE checkin_date BETWEEN #{start} AND #{end} ORDER BY checkin_date")
    List<Checkin> selectByMonth(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
