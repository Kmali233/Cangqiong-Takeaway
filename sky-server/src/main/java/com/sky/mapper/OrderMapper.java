package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.GoodsSalesDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper {

    /**
    * 插入订单数据
    * @param orders
    */
    void insert(Orders orders);

    /**
     * 根据订单号查询订单
     * @param orderNumber
     */
    @Select("select * from orders where number = #{orderNumber}")
    Orders getByNumber(String orderNumber);

    /**
     * 修改订单信息
     * @param orders
     */
    void update(Orders orders);

    /**
     * 分页查询订单信息
     * @param ordersPageQueryDTO
     * @return
     */
    Page<Orders> getOrderlList(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 根据id查询订单
     * @param id
     * @return
     */
    @Select("select * from orders where id = #{id}")
    Orders getOrderByID(Long id);

    /**
     * 根据取消订单数据
     * @param id
     */
    @Select("update orders set status = 6 where id = #{id}")
    void cancelById(Long id);

    /**
     * 确认订单
     * @param id
     */
    @Update("update orders set status = 3 where id = #{id}")
    void confirmById(Long id);

    /**
     * 拿到各个状态的数量
     * @param confirmed
     * @return
     */
    @Select("select count(id) from orders where status = #{confirmed}")
    Integer confirmedcount(Integer confirmed);

    /**
     * 根据id查询订单状态
     * @param id
     * @return
     */
    @Select("select status from orders where id = #{id}")
    Integer stateByID(Long id);

    /**
     * 根据id查询订单支付状态
     * @param id
     * @return
     */
    @Select("select pay_status from orders where id = #{id}")
    Integer payStatusByID(Long id);

    /**
     * 派送订单
     * @param id
     */
    @Update("update orders set status = 4 where id = #{id}")
    void deliveryById(Long id);

    /**
     * 完成订单
     * @param id
     */
    @Update("update orders set status = 5 where id = #{id}")
    void completeById(Long id);

    /**
     * 获取指定时间之前状态为1的订单
     * @param time
     * @return
     */
    @Select("select * from orders where status = 1 and order_time < #{time}")
    List<Orders> getByStatusAndOrderTimeLT(LocalDateTime time);

    /**
     * 统计指定时间段的营业额
     * @param map
     * @return
     */
    Double sumByMap(Map map);

    /**
     * 统计指定时间段的订单数量
     * @param map
     * @return
     */
    Integer countByMap(Map map);

    /**
     * 统计指定时间段的新增用户数量
     * @param map
     * @return
     */
    Integer newUserCountByMap(Map map);

    /**
     * 统计指定时间段有效订单数量
     * @param map
     * @return
     */
    Integer validOrderByMap(Map map);


    /**
     * 统计指定时间段销量排名前10
     * @param beginTime,endTime
     * @return
     */
    List<GoodsSalesDTO> getSalesTop10(LocalDateTime beginTime, LocalDateTime endTime);
}
