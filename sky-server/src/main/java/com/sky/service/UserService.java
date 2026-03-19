package com.sky.service;

import com.sky.dto.UserLoginDTO;
import com.sky.entity.Dish;
import com.sky.entity.User;
import com.sky.vo.DishVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public interface UserService {
    User wxLogin(UserLoginDTO userLoginDTO);

    Dish getDishbyId(Long categoryId);

    List<DishVO> listById(Long categoryId);
}
