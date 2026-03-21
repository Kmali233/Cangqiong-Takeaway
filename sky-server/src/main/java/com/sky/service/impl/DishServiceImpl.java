package com.sky.service.impl;

import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.context.BaseContext;
import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.entity.DishFlavor;
import com.sky.exception.DeletionNotAllowedException;
import com.sky.mapper.DishFlavorMapper;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.result.PageResult;
import com.sky.service.DishService;
import com.sky.vo.DishVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.github.pagehelper.Page;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class DishServiceImpl implements DishService {


    @Autowired
    private DishMapper dishMapper;
    @Autowired
    private DishFlavorMapper dishFlavorMapper;
    @Autowired
    private SetmealDishMapper setmealDishMapper;

    @Override
    public void saveWithFlavor(DishDTO dishDTO) {

        Dish dish = new Dish();
        BeanUtils.copyProperties(dishDTO, dish);

        dish.setCreateTime(LocalDateTime.now());
        dish.setUpdateTime(LocalDateTime.now());
        dish.setCreateUser(BaseContext.getCurrentId());
        dish.setUpdateUser(BaseContext.getCurrentId());

        dishMapper.save(dish);

        //获取insert语句生成的主键值
        Long dishId = dish.getId();

        List<DishFlavor> flavors = dishDTO.getFlavors();
        if (flavors != null && flavors.size() > 0) {
            flavors.forEach(dishFlavor -> {
                dishFlavor.setDishId(dishId);
            });
            //向口味表插入n条数据
            dishFlavorMapper.insertBatch(flavors);
        }
    }

    @Override
    public PageResult pageQuery(DishPageQueryDTO dishPageQueryDTO) {
        PageHelper.startPage(dishPageQueryDTO.getPage(),dishPageQueryDTO.getPageSize());
        // 调用mapper分页查询拿到数据Page
        Page<DishVO> page = dishMapper.pageQuery(dishPageQueryDTO);
        // 封装成PageResult,里面只包括总数和数据 并返回
        return new PageResult(page.getTotal(), page.getResult());

    }

    @Override
    @Transactional   // 开启事务
    public void delete(List<Long> ids) {
        //判断当前菜品是否能够删除---是否存在起售中的菜品？？
        for(Long id : ids){
            Dish dish = dishMapper.getByID(id);
            if (dish.getStatus() == StatusConstant.ENABLE){
                throw new DeletionNotAllowedException(MessageConstant.DISH_ON_SALE);
            }
        }

        //判断当前菜品是否能够删除---是否被套餐关联了？？
        List<Long> setmealid = setmealDishMapper.getSetmealIdsByDishIds(ids);
        if (setmealid != null && setmealid.size() > 0){
            throw new DeletionNotAllowedException(MessageConstant.DISH_BE_RELATED_BY_SETMEAL);
        }

        //删除菜品表中的菜品、口味数据
        for(Long id : ids){
            dishMapper.delete(id);
            dishFlavorMapper.deleteByDishIds(id);
        }

    }

    @Override
    public void update(DishDTO dishDTO) {
        // 创建菜品对象
        Dish dish = new Dish();
        BeanUtils.copyProperties(dishDTO, dish);
        dish.setUpdateTime(LocalDateTime.now());
        dish.setUpdateUser(BaseContext.getCurrentId());
        // 修改菜品数据
        dishMapper.update(dish);

        // 删除原有的口味数据
        Long id = dishDTO.getId();
        dishFlavorMapper.deleteByDishIds(id);

        // 添加新的口味数据
        List<DishFlavor> flavors = dishDTO.getFlavors();
        if (flavors != null && flavors.size() > 0){
            for(DishFlavor flavor : flavors){
                flavor.setDishId(id);
            }
            dishFlavorMapper.insertBatch(flavors);
        }
    }

    @Override
    public DishVO getById(Long id) {
        // 查询菜品数据
        Dish dish = dishMapper.getByID(id);
        DishVO dishVO = new DishVO();
        // 拷贝
        BeanUtils.copyProperties(dish, dishVO);

        // 设置分类名称（不用了,前端可以自动从缓存获取）

        // 查询口味数据
        List<DishFlavor> dishflavor = dishFlavorMapper.getByDishId(id);
        dishVO.setFlavors(dishflavor);

        return dishVO;
    }


    @Override
    public List<Dish> getlistBycategoryId(Long categoryId) {

        List<Dish> list = dishMapper.getlistBycategoryId(categoryId);

        return list;
    }

    /**
     * 根据分类id查询菜品选项
     * @param dish
     * @return
     */
    @Override
    public List<DishVO> listWithFlavor(Dish dish) {
        List<DishVO> dishVOList = new ArrayList<>();
        // 拿到基本数据
        List<Dish> dishes = dishMapper.getlistBycategoryId(dish.getCategoryId());
        for (Dish d : dishes){
            DishVO dishVO = new DishVO();
            BeanUtils.copyProperties(d, dishVO);

            //拿到关联的口味数据
            List<DishFlavor> flavorList = dishFlavorMapper.getByDishId(d.getId());
            dishVO.setFlavors(flavorList);
            dishVOList.add(dishVO);
        }


        return dishVOList;
    }
}
