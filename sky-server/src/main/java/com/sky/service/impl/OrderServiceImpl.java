package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.context.BaseContext;
import com.sky.dto.*;
import com.sky.entity.*;
import com.sky.exception.AddressBookBusinessException;
import com.sky.exception.OrderBusinessException;
import com.sky.exception.ShoppingCartBusinessException;
import com.sky.mapper.*;
import com.sky.properties.WeChatProperties;
import com.sky.result.PageResult;
import com.sky.service.OrderService;
import com.sky.utils.HttpClientUtil;
import com.sky.utils.WeChatPayUtil;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
import com.sky.websocket.WebSocketServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    @Autowired
    private WeChatProperties weChatProperties;
    @Autowired
    private WebSocketServer webSocketServer;

    @Value("${sky.shop.address}")
    private String shopAddress;
    @Value("${sky.baidu.ak}")
    private String ak;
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

//        检查客户的收货地址是否超出配送范围
//        checkOutOfRange(shopAddress);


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
     * 检查客户的收货地址是否超出配送范围
     * @param address
     */
    private void checkOutOfRange(String address) {
        Map map = new HashMap();
        map.put("address",shopAddress);
        map.put("output","json");
        map.put("ak",ak);

        //获取店铺的经纬度坐标
        String shopCoordinate = HttpClientUtil.doGet("https://api.map.baidu.com/geocoding/v3", map);

        JSONObject jsonObject = JSON.parseObject(shopCoordinate);
        if(!jsonObject.getString("status").equals("0")){
            throw new OrderBusinessException("店铺地址解析失败");
        }

        //数据解析
        JSONObject location = jsonObject.getJSONObject("result").getJSONObject("location");
        String lat = location.getString("lat");
        String lng = location.getString("lng");
        //店铺经纬度坐标
        String shopLngLat = lat + "," + lng;

        map.put("address",address);
        //获取用户收货地址的经纬度坐标
        String userCoordinate = HttpClientUtil.doGet("https://api.map.baidu.com/geocoding/v3", map);

        jsonObject = JSON.parseObject(userCoordinate);
        if(!jsonObject.getString("status").equals("0")){
            throw new OrderBusinessException("收货地址解析失败");
        }

        //数据解析
        location = jsonObject.getJSONObject("result").getJSONObject("location");
        lat = location.getString("lat");
        lng = location.getString("lng");
        //用户收货地址经纬度坐标
        String userLngLat = lat + "," + lng;

        map.put("origin",shopLngLat);
        map.put("destination",userLngLat);
        map.put("steps_info","0");

        //路线规划
        String json = HttpClientUtil.doGet("https://api.map.baidu.com/directionlite/v1/driving", map);

        jsonObject = JSON.parseObject(json);
        if(!jsonObject.getString("status").equals("0")){
            throw new OrderBusinessException("配送路线规划失败");
        }

        //数据解析
        JSONObject result = jsonObject.getJSONObject("result");
        JSONArray jsonArray = (JSONArray) result.get("routes");
        Integer distance = (Integer) ((JSONObject) jsonArray.get(0)).get("distance");

        if(distance > 5000){
            //配送距离超过5000米
            throw new OrderBusinessException("超出配送范围");
        }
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
//        JSONObject jsonObject = weChatPayUtil.pay(
//                ordersPaymentDTO.getOrderNumber(), //商户订单号
//                new BigDecimal(0.01), //支付金额，单位 元
//                "苍穹外卖订单", //商品描述
//                user.getOpenid() //微信用户的openid
//        );

        // 临时模拟微信支付返回数据（测试用）
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("code", "SUCCESS");
        jsonObject.put("nonceStr", "test_nonce_str_" + System.currentTimeMillis());
        jsonObject.put("package", "prepay_id=test_prepay_id_" + System.currentTimeMillis());
        jsonObject.put("signType", "RSA");
        jsonObject.put("timeStamp", String.valueOf(System.currentTimeMillis() / 1000));
        jsonObject.put("paySign", "test_pay_sign");


//        if (jsonObject.getString("code") != null && jsonObject.getString("code").equals("ORDERPAID")) {
//            throw new OrderBusinessException("该订单已支付");
//        }
//        OrderPaymentVO vo = jsonObject.toJavaObject(OrderPaymentVO.class);
//        vo.setPackageStr(jsonObject.getString("package"));


        // 模拟支付成功，调用支付成功处理逻辑
        paySuccess(ordersPaymentDTO.getOrderNumber());

        // 返回空的支付参数给前端，让小程序认为支付已完成
        OrderPaymentVO vo = new OrderPaymentVO();
        vo.setNonceStr("mock_nonce_str");
        vo.setPackageStr("mock_package");
        vo.setSignType("RSA");
        vo.setTimeStamp(String.valueOf(System.currentTimeMillis() / 1000));
        vo.setPaySign("mock_pay_sign");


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

        //通过websocket向客户端浏览器推送消息 type orderId content
        Map map = new HashMap();
        map.put("type",1); // 1表示来单提醒 2表示客户催单
        map.put("orderId",ordersDB.getId());
        map.put("content", "订单号：" + outTradeNo);

        String json = JSON.toJSONString(map);
        webSocketServer.sendToAllClient(json);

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
        orderMapper.cancelById(cancelDTO.getId());
        Orders order = orderMapper.getOrderByID(cancelDTO.getId());
        order.setRejectionReason(cancelDTO.getCancelReason());
        orderMapper.update(order);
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

    @Override
    @Transactional
    public void confirmById(OrdersConfirmDTO ordersConfirmDTO) {
        Long id = ordersConfirmDTO.getId();
        orderMapper.confirmById(id);
    }

    @Override
    public OrderStatisticsVO statistics() {

        OrderStatisticsVO orderStatisticsVO = new OrderStatisticsVO();
        // 拿到待派送数量
        Integer confirmed = orderMapper.confirmedcount(Orders.CONFIRMED);
        // 拿到派送中数量
        Integer deliveryInProgress = orderMapper.confirmedcount(Orders.DELIVERY_IN_PROGRESS);
        // 拿到待接单数量
        Integer toBeConfirmed = orderMapper.confirmedcount(Orders.TO_BE_CONFIRMED);

        orderStatisticsVO.setConfirmed(confirmed);
        orderStatisticsVO.setDeliveryInProgress(deliveryInProgress);
        orderStatisticsVO.setToBeConfirmed(toBeConfirmed);

        return orderStatisticsVO;
    }

    @Override
    @Transactional
    public void rejectionById(OrdersRejectionDTO ordersRejectionDTO) throws Exception {
        // 根据id查询订单
        Orders ordersDB = orderMapper.getOrderByID(ordersRejectionDTO.getId());
        // 根据id查询订单状态
        Integer state = orderMapper.stateByID(ordersRejectionDTO.getId());
        // 订单只有存在且状态为2（待接单）才可以拒单
        if (state != Orders.TO_BE_CONFIRMED){
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }

        //支付状态
        Integer payStatus = orderMapper.payStatusByID(ordersRejectionDTO.getId());
        if(payStatus == StatusConstant.ENABLE){
            // 退款
            String refund = weChatPayUtil.refund(  // 退款金额
                    ordersDB.getNumber(),
                    ordersDB.getNumber(),
                    new BigDecimal(0.01),
                    new BigDecimal(0.01));
            log.info("申请退款：{}", refund);
        }

        // 拒单需要退款，根据订单id更新订单状态、拒单原因、取消时间
        ordersDB.setStatus(Orders.CANCELLED);
        ordersDB.setRejectionReason(ordersRejectionDTO.getRejectionReason());
        ordersDB.setCancelTime(LocalDateTime.now());

        orderMapper.update(ordersDB);

    }

    @Override
    public void deliveryById(Long id) {
        orderMapper.deliveryById(id);
    }

    @Override
    public void completeById(Long id) {
        orderMapper.completeById(id);
    }

    /**
     * 订单催单
     * @param id
     */
    @Override
    public void reminderById(Long id) {
        Orders order = orderMapper.getOrderByID(id);
        // 校验订单是否存在
        if (order == null) {
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }

        String number = order.getNumber();

        Map map = new HashMap();
        map.put("type", 2);  //1表示来单提醒 2表示客户催单
        map.put("orderId", id);
        map.put("content", "订单号：" + number);

        //通过websocket向客户端浏览器推送消息
        String jsonString = JSON.toJSONString(map);
        webSocketServer.sendToAllClient(jsonString);
    }


}