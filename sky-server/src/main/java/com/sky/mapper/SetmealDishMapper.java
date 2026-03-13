package com.sky.mapper;

import com.sky.entity.SetmealDish;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SetmealDishMapper {


    void save_setmeal(List<SetmealDish> setmealDishes);


    List<Long> getSetmealIdsByDishIds(List<Long> ids);

    @Delete("delete from sky_take_out.setmeal_dish where setmeal_id = #{setmeal_id}")
    void deletesetmealDish(Long setmeal_id);
}
