package com.sky.service.impl;

import com.sky.dto.SetmealDTO;
import com.sky.entity.SetmealDish;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.service.DishService;
import com.sky.service.SetmealService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class SetmealServiceImpl implements SetmealService {

    @Autowired
    private SetmealMapper setmealMapper;
    @Autowired
    private SetmealDishMapper setmealDishMapper;

    @Override
    public void save(SetmealDTO setmealDTO) {
        // 把数据中的套餐菜品关系分离出来
        List<SetmealDish> setmealDishes = setmealDTO.getSetmealDishes();
        // 插入套餐菜品关系
        setmealDishMapper.save_setmeal(setmealDishes);
        // 插入套餐数据
        setmealMapper.save_setmealDTO(setmealDTO);

        // 还差测试
    }
}
