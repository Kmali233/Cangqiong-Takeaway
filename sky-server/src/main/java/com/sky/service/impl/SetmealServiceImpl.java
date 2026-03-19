package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.context.BaseContext;
import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.exception.DeletionNotAllowedException;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.DishService;
import com.sky.service.SetmealService;
import com.sky.vo.DishItemVO;
import com.sky.vo.SetmealVO;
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
        Long id = setmeal.getId();
        for(SetmealDish setmealDish : setmealDishes){
            setmealDish.setSetmealId(id);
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
                throw new DeletionNotAllowedException("当前状态为起售状态，不能删除");
            }
            // 删除套餐
            setmealMapper.deletesetmeal(id);
            // 删除套餐里关联的菜品
            setmealDishMapper.deletesetmealDish(id);
        }

    }

    @Override
    @Transactional
    public void update(SetmealDTO setmealDTO) {
        // 改套餐信息
        Setmeal setmeal = new Setmeal();
        BeanUtils.copyProperties(setmealDTO, setmeal);
        setmeal.setUpdateTime(LocalDateTime.now());
        setmeal.setUpdateUser(BaseContext.getCurrentId());
        setmealMapper.update(setmeal);

        // 先删除原来的
        setmealDishMapper.deletesetmealDish(setmeal.getId());

        // 改套餐菜品关系的数据
        List<SetmealDish> setmealDishes = setmealDTO.getSetmealDishes();

        // 添加菜品关系的setmeal_id
        for(SetmealDish setmealDish : setmealDishes){
            setmealDish.setSetmealId(setmeal.getId());
        }

        // 再添加新的
        setmealDishMapper.save_setmeal(setmealDishes);

    }


    @Override
    public SetmealVO getById(Long id) {
        // 根据id拿到套餐数据
        Setmeal setmeal = setmealMapper.getsetmealById(id);
        SetmealVO setmealVO = new SetmealVO();
        BeanUtils.copyProperties(setmeal, setmealVO);
        // 再拿到套数套餐和菜品关系数据
        List<SetmealDish> setmealDishes =setmealDishMapper.getSetmealIdsBySetmealId(id);
        // 把关系数据放到套餐VO中
        setmealVO.setSetmealDishes(setmealDishes);

        return setmealVO;
    }

    @Override
    public void startOrStop(Integer status, Long id) {
        setmealMapper.startOrStop(status,id);

    }

    @Override
    public List<SetmealVO> listById(Long categoryId) {

        List<SetmealVO> list = setmealMapper.getsetmealListById(categoryId);
        return list;
    }
    /**
     * 根据套餐id查询包含的菜品列表
     * @param id
     * @return
     */
    @Override
    public List<DishItemVO> getDishbyId(Long id) {

        List<DishItemVO> list = setmealDishMapper.getDishbyId(id);

        return list;

    }


}
