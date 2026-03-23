package com.sky.service;

import com.sky.dto.OrdersSubmitDTO;
import com.sky.vo.OrderSubmitVO;
import org.springframework.stereotype.Service;

@Service
public interface OrderService {

    /**
     * 用户下单
     * @param ordersSubmit
     * @return
     */
    OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmit);
}
