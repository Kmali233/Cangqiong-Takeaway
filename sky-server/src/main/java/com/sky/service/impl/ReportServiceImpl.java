package com.sky.service.impl;

import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.service.ReportService;
import com.sky.vo.TurnoverReportVO;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.util.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportServiceImpl implements ReportService {

    @Autowired
    private OrderMapper orderMapper;

    @Override
    public TurnoverReportVO turnoverStatistics(LocalDate begin, LocalDate end) {
        TurnoverReportVO turnoverReportVO = new TurnoverReportVO();

        // 一、获取日期列表
        List<LocalDate> dateList = new ArrayList<>();
        LocalDate begintime = begin;
        LocalDate endtime = end;

        dateList.add(begintime);
        while (!begintime.equals(endtime)) {
            begintime = begintime.plusDays(1);
            dateList.add(begintime);
        }
        String dateListString = StringUtils.join(dateList, ",");
        turnoverReportVO.setDateList(dateListString);


        // 二、获取营业额列表
        List<Double> turnoverList = new ArrayList<>();
        for (LocalDate date : dateList) {
            Map map = new HashMap();
            map.put("begin",begin);
            map.put("end",date);
            map.put("status", Orders.COMPLETED);

            Double turnover = orderMapper.sumByMap(map);
            turnover = turnover == null ? 0.0 : turnover;
            turnoverList.add(turnover);
        }
        String turnoverListString = StringUtils.join(turnoverList, ",");
        turnoverReportVO.setTurnoverList(turnoverListString);

        return turnoverReportVO;

    }
}
