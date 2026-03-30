package com.sky.service.impl;

import com.sky.dto.GoodsSalesDTO;
import com.sky.entity.OrderDetail;
import com.sky.entity.Orders;
import com.sky.mapper.OrderDetailMapper;
import com.sky.mapper.OrderMapper;
import com.sky.service.ReportService;
import com.sky.service.WorkspaceService;
import com.sky.vo.*;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.util.StringUtil;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportServiceImpl implements ReportService {

    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderDetailMapper orderDetailMapper;
    @Autowired
    private WorkspaceService workspaceService;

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
            LocalDateTime beginTime = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);
            map.put("begin",beginTime);
            map.put("end",endTime);
            map.put("status", Orders.COMPLETED);

            Double turnover = orderMapper.sumByMap(map);
            turnover = turnover == null ? 0.0 : turnover;
            turnoverList.add(turnover);
        }
        String turnoverListString = StringUtils.join(turnoverList, ",");
        turnoverReportVO.setTurnoverList(turnoverListString);

        return turnoverReportVO;

    }

    /**
     * 用户统计
     * @param begin
     * @param end
     * @return
     */
    @Override
    public UserReportVO userStatistics(LocalDate begin, LocalDate end) {
        UserReportVO userReportVO = new UserReportVO();

        // 一、拿到时间列表
        List<LocalDate> dateList = new ArrayList<>();
        LocalDate begintime = begin;
        LocalDate endtime = end;

        dateList.add(begintime);
        while (!begintime.equals(endtime)) {
            begintime = begintime.plusDays(1);
            dateList.add(begintime);
         }
        String dateListString = StringUtils.join(dateList, ",");
        userReportVO.setDateList(dateListString);

        // 二、拿到用户总量列表、拿到新增用户列表
        List<Integer> totalUserList = new ArrayList<>();
        List<Integer> newUserList = new ArrayList<>();
        for (LocalDate date : dateList){
            Map map = new HashMap();
            LocalDateTime beginTime = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);
            map.put("end",endTime);
            map.put("begin",beginTime);

            Integer totalUser = orderMapper.countByMap(map);
            totalUser = totalUser == null ? 0 : totalUser;
            totalUserList.add(totalUser);

            Integer newUser = orderMapper.newUserCountByMap(map);
            newUser = newUser == null ? 0 : newUser;
            newUserList.add(newUser);
        }
        String totalUserListString = StringUtils.join(totalUserList, ",");
        userReportVO.setTotalUserList(totalUserListString);

        String newUserListString = StringUtils.join(newUserList, ",");
        userReportVO.setNewUserList(newUserListString);

        return userReportVO;

    }

    /**
     * 订单统计
     * @param begin
     * @param end
     * @return
     */
    @Override
    public OrderReportVO ordersStatistics(LocalDate begin, LocalDate end) {
        OrderReportVO orderReportVO = new OrderReportVO();

        // 一、拿到时间列表
        List<LocalDate> dateList = new ArrayList<>();
        LocalDate begintime = begin;
        LocalDate endtime = end;

        dateList.add(begintime);
        while (!begintime.equals(endtime)) {
            begintime = begintime.plusDays(1);
            dateList.add(begintime);
        }
        String dateListString = StringUtils.join(dateList, ",");
        orderReportVO.setDateList(dateListString);

        // 二、拿到订单总数、每日订数
        List<Integer> orderDayCountList = new ArrayList<>();  // 每日订数
        Integer totalOrderCount = 0;  // 订单总数
        for (LocalDate date : dateList) {
            LocalDateTime beginTime = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);
            Map map = new HashMap();
            map.put("begin",beginTime);
            map.put("end",endTime);
            Integer orderCount = orderMapper.countByMap(map);
            orderCount = orderCount == null ? 0 : orderCount;
            // 拿到每日订数
            orderDayCountList.add(orderCount);
            totalOrderCount = totalOrderCount + orderCount;

        }
        String orderDayCount = StringUtils.join(orderDayCountList, ",");

        orderReportVO.setTotalOrderCount(totalOrderCount);
        orderReportVO.setOrderCountList(orderDayCount);

        // 三、拿到有效订单数、每日有效订单数
        List<Integer> validOrderDayCountList = new ArrayList<>();
        Integer validOrderCount = 0;
        for (LocalDate date : dateList) {
            LocalDateTime beginTime = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);
            Map map = new HashMap();
            map.put("begin",beginTime);
            map.put("end",endTime);
            map.put("status",Orders.COMPLETED);
            Integer orderCount = orderMapper.validOrderByMap(map);
            orderCount = orderCount == null ? 0 : orderCount;
            //每日有效订单数
            validOrderDayCountList.add(orderCount);

            validOrderCount = validOrderCount + orderCount;
        }
        String validOrderDayCount = StringUtils.join(validOrderDayCountList, ",");

        orderReportVO.setValidOrderCount(validOrderCount);
        orderReportVO.setValidOrderCountList(validOrderDayCount);

        // 四、拿到订单完成率
        Double orderCompletionRate = validOrderCount.doubleValue() / totalOrderCount;
        orderReportVO.setOrderCompletionRate(orderCompletionRate);

        return orderReportVO;
    }

    /**
     * 销量排名
     * @param begin
     * @param end
     * @return
     */
    @Override
    public SalesTop10ReportVO top10(LocalDate begin, LocalDate end) {
        SalesTop10ReportVO salesTop10ReportVO = new SalesTop10ReportVO();

        // 一、获取名字列表
        LocalDateTime beginTime = LocalDateTime.of(begin, LocalTime.MIN);
        LocalDateTime endTime = LocalDateTime.of(begin, LocalTime.MAX);

        List<GoodsSalesDTO> salesTop10 = orderMapper.getSalesTop10(beginTime,endTime);
        /*
        使用 Stream API 对 salesTop10 集合进行转换:
        stream(): 将集合转为流
        map(GoodsSalesDTO::getName): 提取每个 GoodsSalesDTO 对象的 name 属性
        collect(Collectors.toList()): 将结果收集为新的 List<String> 集合
        功能: 从销量排行榜中提取所有菜品名称，组成一个新的列表。
         */
        List<String> names = salesTop10.stream().map(GoodsSalesDTO::getName).collect(Collectors.toList());

        String nameListString = StringUtils.join(names, ",");
        salesTop10ReportVO.setNameList(nameListString);

        // 二、获取销量列表
        List<Integer> numbers = salesTop10.stream().map(GoodsSalesDTO::getNumber).collect(Collectors.toList());
        String numberList = StringUtils.join(numbers, ",");
        salesTop10ReportVO.setNumberList(numberList);

        return salesTop10ReportVO;
    }

    /**
     * 导出营业数据
     * @param response
     */
    @Override
    public void exportBusinessData(HttpServletResponse response) {
        //1. 查询数据库，获取营业数据---查询最近30天的运营数据
        // minusDays方法: 返回一个LocalDate对象，该对象表示当前日期减去指定天数后的日期。
        LocalDate dateBegin = LocalDate.now().minusDays(30);
        LocalDate dateEnd = LocalDate.now().minusDays(1);

        //查询概览数据(数据都封装在BusinessDataVO)
        BusinessDataVO businessDataVO = workspaceService.getBusinessData(LocalDateTime.of(dateBegin, LocalTime.MIN), LocalDateTime.of(dateEnd, LocalTime.MAX));

        //2. 通过POI将数据写入到Excel文件中
        InputStream in = this.getClass().getClassLoader().getResourceAsStream("template/运营数据报表模板.xlsx");

        try {
            //基于模板文件创建一个新的Excel文件
            XSSFWorkbook excel = new XSSFWorkbook(in);

            //获取表格文件的Sheet页
            XSSFSheet sheet = excel.getSheet("Sheet1");

            //填充数据--时间
            sheet.getRow(1).getCell(1).setCellValue("时间：" + dateBegin + "至" + dateEnd);

            //获得第4行
            XSSFRow row = sheet.getRow(3);
            row.getCell(2).setCellValue(businessDataVO.getTurnover());
            row.getCell(4).setCellValue(businessDataVO.getOrderCompletionRate());
            row.getCell(6).setCellValue(businessDataVO.getNewUsers());

            //获得第5行
            row = sheet.getRow(4);
            row.getCell(2).setCellValue(businessDataVO.getValidOrderCount());
            row.getCell(4).setCellValue(businessDataVO.getUnitPrice());

            //填充明细数据
            for (int i = 0; i < 30; i++) {
                LocalDate date = dateBegin.plusDays(i);
                //查询某一天的营业数据
                BusinessDataVO businessData = workspaceService.getBusinessData(LocalDateTime.of(date, LocalTime.MIN), LocalDateTime.of(date, LocalTime.MAX));

                //获得某一行
                row = sheet.getRow(7 + i);
                row.getCell(1).setCellValue(date.toString());
                row.getCell(2).setCellValue(businessData.getTurnover());
                row.getCell(3).setCellValue(businessData.getValidOrderCount());
                row.getCell(4).setCellValue(businessData.getOrderCompletionRate());
                row.getCell(5).setCellValue(businessData.getUnitPrice());
                row.getCell(6).setCellValue(businessData.getNewUsers());
            }

            //3. 通过输出流将Excel文件下载到客户端浏览器
            ServletOutputStream out = response.getOutputStream();
            excel.write(out);

            //关闭资源
            out.close();
            excel.close();

        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

}
