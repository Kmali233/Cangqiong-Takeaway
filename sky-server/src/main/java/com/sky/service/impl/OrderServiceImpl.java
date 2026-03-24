package com.sky.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.context.BaseContext;
import com.sky.dto.*;
import com.sky.entity.*;
import com.sky.exception.AddressBookBusinessException;
import com.sky.exception.OrderBusinessException;
import com.sky.exception.ShoppingCartBusinessException;
import com.sky.mapper.*;
import com.sky.result.PageResult;
import com.sky.service.OrderService;
import com.sky.utils.WeChatPayUtil;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class OrderServiceImpl implements OrderService {

    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private AddressBookMapper addressBookMapper;
    @Autowired
    private ShoppingCartMapper shoppingCartMapper;
    @Autowired
    private OrderDetailMapper orderDetailMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WeChatPayUtil weChatPayUtil;

    /**
     * 用户下单
     *
     * @param ordersSubmit
     * @return
     */
    @Override
    @Transactional
    public OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmit) {
        //1. 判断购物车、地址是否为空
        // 拿到地址
        AddressBook addressbook = addressBookMapper.getById(ordersSubmit.getAddressBookId());
        // 拿到购物车
        Long userId = BaseContext.getCurrentId();
        List<ShoppingCart> carts = shoppingCartMapper.list(userId);

        if (addressbook == null) {
            // 如果为空，直接抛出
            throw new AddressBookBusinessException(MessageConstant.ADDRESS_BOOK_IS_NULL);
        }
        if (carts == null || carts.size() == 0) {
            throw new ShoppingCartBusinessException(MessageConstant.SHOPPING_CART_IS_NULL);
        }

        //2. 向订单表插入1条数据
        Orders orders = new Orders();
        BeanUtils.copyProperties(ordersSubmit, orders);
        orders.setOrderTime(LocalDateTime.now());
        orders.setPayStatus(Orders.UN_PAID);
        orders.setStatus(Orders.PENDING_PAYMENT);
        orders.setNumber(String.valueOf(System.currentTimeMillis()));
        orders.setAddress(addressbook.getDetail());
        orders.setPhone(addressbook.getPhone());
        orders.setConsignee(addressbook.getConsignee());
        orders.setUserId(userId);

        orderMapper.insert(orders);

        //3. 向订单明细表插入n条数据
        List<OrderDetail> orderDetailList = new ArrayList<>();
        for (ShoppingCart cart : carts) {
            OrderDetail orderDetail = new OrderDetail();
            BeanUtils.copyProperties(cart, orderDetail);
            orderDetail.setOrderId(orders.getId());
            orderDetailList.add(orderDetail);
        }

        orderDetailMapper.insertBatch(orderDetailList);

        // 4. 清空当前用户的购物车数据
        shoppingCartMapper.clean(userId);

        // 5. 封装VO并返回
        OrderSubmitVO vo = OrderSubmitVO.builder()
                .id(orders.getId())
                .orderNumber(orders.getNumber())
                .orderAmount(orders.getAmount())
                .orderTime(orders.getOrderTime())
                .build();

        return vo;
    }


    /**
     * 订单支付
     *
     * @param ordersPaymentDTO
     * @return
     */
    public OrderPaymentVO payment(OrdersPaymentDTO ordersPaymentDTO) throws Exception {
        // 当前登录用户id
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.getById(userId);

        //调用微信支付接口，生成预支付交易单
        JSONObject jsonObject = weChatPayUtil.pay(
                ordersPaymentDTO.getOrderNumber(), //商户订单号
                new BigDecimal(0.01), //支付金额，单位 元
                "苍穹外卖订单", //商品描述
                user.getOpenid() //微信用户的openid
        );

        if (jsonObject.getString("code") != null && jsonObject.getString("code").equals("ORDERPAID")) {
            throw new OrderBusinessException("该订单已支付");
        }

        OrderPaymentVO vo = jsonObject.toJavaObject(OrderPaymentVO.class);
        vo.setPackageStr(jsonObject.getString("package"));

        return vo;
    }

    /**
     * 支付成功，修改订单状态
     *
     * @param outTradeNo
     */
    public void paySuccess(String outTradeNo) {

        // 根据订单号查询订单
        Orders ordersDB = orderMapper.getByNumber(outTradeNo);

        // 根据订单id更新订单的状态、支付方式、支付状态、结账时间
        Orders orders = Orders.builder()
                .id(ordersDB.getId())
                .status(Orders.TO_BE_CONFIRMED)
                .payStatus(Orders.PAID)
                .checkoutTime(LocalDateTime.now())
                .build();

        orderMapper.update(orders);
    }

    @Override
    public PageResult historyOrders(Integer page, Integer pageSize, Integer status) {
        Long currentId = BaseContext.getCurrentId();
        // 设置分页
        PageHelper.startPage(page, pageSize);

        OrdersPageQueryDTO ordersPageQueryDTO = new OrdersPageQueryDTO();
        ordersPageQueryDTO.setUserId(currentId);
        ordersPageQueryDTO.setStatus(status);

        // 分页条件查询
        // 拿到订单
        Page<Orders> pagelist = orderMapper.getOrderlList(ordersPageQueryDTO);

        // 创建OrderVO
        List<OrderVO> list = new ArrayList<>();


        for (Orders orders : pagelist) {
            // 拿到订单详情
            Long orderid = orders.getId();
            List<OrderDetail> orderDetailList = orderDetailMapper.getOrderDetailList(orderid);

            // 全部赋值给orderVO，传到list里
            OrderVO orderVO = new OrderVO();
            BeanUtils.copyProperties(orders, orderVO);
            orderVO.setOrderDetailList(orderDetailList);
            list.add(orderVO);
        }

        return new PageResult(pagelist.getTotal(), list);
    }

    @Override
    public OrderVO orderDetail(Long id) {

        // 拿到订单
        Orders orders = orderMapper.getOrderByID(id);
        OrderVO orderVO = new OrderVO();
        BeanUtils.copyProperties(orders, orderVO);
        // 拿到订单详情
        List<OrderDetail> orderDetailList = orderDetailMapper.getOrderDetailList(id);
        orderVO.setOrderDetailList(orderDetailList);

        return orderVO;
    }

    @Override
    @Transactional
    public void cancel(OrdersCancelDTO cancelDTO) {
        orderMapper.deleteById(cancelDTO.getId());
        orderDetailMapper.deleteById(cancelDTO.getId());
    }

    @Override
    @Transactional
    public void repetition(Long id) {
        // 一、新增订单

        // 拿到之前订单
        Orders orderByID = orderMapper.getOrderByID(id);
        //复制一份
        Orders newOrder = new Orders();
        newOrder.setId(null);
        newOrder.setOrderTime(LocalDateTime.now());
        newOrder.setPayStatus(Orders.UN_PAID);
        BeanUtils.copyProperties(orderByID, newOrder);
        // 新增订单
        orderMapper.insert(newOrder);

        // 二、新增订单菜品
        // 拿到之前订单
        List<OrderDetail> orderDetailList = orderDetailMapper.getOrderDetailList(id);
        //复制一份
        List<OrderDetail> newOrderDetailList = new ArrayList<>();
        for (OrderDetail orderDetail : orderDetailList) {
            orderDetail.setId(null);
            orderDetail.setOrderId(newOrder.getId());
            newOrderDetailList.add(orderDetail);
        }
        // 新增订单
        orderDetailMapper.insertBatch(newOrderDetailList);

    }

    @Override
    public PageResult ordersSearch(OrdersPageQueryDTO ordersPageQueryDTO) {
        // 创建分页条件
        PageHelper.startPage(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize());
        // 分页查询
        Page<Orders> page = orderMapper.getOrderlList(ordersPageQueryDTO);
        List<OrderVO> list = new ArrayList<>();
        // 创建OrderVO,把订单和订单详情复制给OrderVO
        for (Orders orders : page) {
            // 把订单复制给OrderVO
            OrderVO orderVO = new OrderVO();
            BeanUtils.copyProperties(orders, orderVO);

            // 拿到订单详情的String格式(***)
            Long id = orders.getId();
            List<OrderDetail> orderDetailList = orderDetailMapper.getOrderDetailList(id);
            String orderDetailListStr = "";
            for (OrderDetail orderDetail : orderDetailList){
                orderDetailListStr += orderDetail.getName() + "*" + orderDetail.getNumber() + "份,";
            }

            orderVO.setOrderDishes(orderDetailListStr);
            list.add(orderVO);
        }

        return new PageResult(page.getTotal(), list);
    }


}