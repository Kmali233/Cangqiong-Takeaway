package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.context.BaseContext;
import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.DishService;
import com.sky.service.SetmealService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;


@Service
public class SetmealServiceImpl implements SetmealService {

    @Autowired
    private SetmealMapper setmealMapper;
    @Autowired
    private SetmealDishMapper setmealDishMapper;

    @Override
    @Transactional
    public void save(SetmealDTO setmealDTO) {
        Setmeal setmeal = new Setmeal();
        BeanUtils.copyProperties(setmealDTO, setmeal);
        setmeal.setCreateTime(LocalDateTime.now());
        setmeal.setUpdateTime(LocalDateTime.now());
        setmeal.setCreateUser(BaseContext.getCurrentId());
        setmeal.setUpdateUser(BaseContext.getCurrentId());
        // 插入套餐数据
        setmealMapper.save_setmeal(setmeal);
        // 把数据中的套餐菜品关系分离出来
        List<SetmealDish> setmealDishes = setmealDTO.getSetmealDishes();
        // 把套餐ID添加到关系表
        Long category_id = setmealDTO.getCategoryId();
        for(SetmealDish setmealDish : setmealDishes){
            setmealDish.setSetmealId(category_id);
        }

        // 插入套餐菜品关系
        setmealDishMapper.save_setmeal(setmealDishes);

    }

    @Override
    public PageResult page(SetmealPageQueryDTO setmealPageQueryDTO) {
        PageHelper.startPage(setmealPageQueryDTO.getPage(), setmealPageQueryDTO.getPageSize());

        Page<Setmeal> page = setmealMapper.page(setmealPageQueryDTO);

        return new PageResult(page.getTotal(), page.getResult());
    }

    @Override
    @Transactional
    public void delete(List<Long> ids) {

        for(Long id : ids){
            // 获取套餐状态
            Integer status = setmealMapper.getStatusById(id);
            if(status == 1){
                throw new RuntimeException("当前状态为起售状态，不能删除");
            }
            Long category_id =setmealMapper.getcategory_id(id);
            // 删除套餐
            setmealMapper.deletesetmeal(id);
            // 删除套餐里关联的菜品
            setmealDishMapper.deletesetmealDish(category_id);

        }

    }


}
