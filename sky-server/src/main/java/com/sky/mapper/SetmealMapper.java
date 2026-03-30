package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Setmeal;
import com.sky.vo.SetmealVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface SetmealMapper {

    /**
     * 根据分类id查询套餐的数量
     * @param id
     * @return
     */
    @Select("select count(id) from sky_take_out.setmeal where category_id = #{categoryId}")
    Integer countByCategoryId(Long id);

    /**
     * 新增套餐
     * @param setmeal
     */
    void save_setmeal(Setmeal setmeal);

    Page<Setmeal> page(SetmealPageQueryDTO setmealPageQueryDTO);

    @Select("select status from sky_take_out.setmeal where id = #{id}")
    Integer getStatusById(Long id);

    @Delete("delete from sky_take_out.setmeal where id = (#{id})")
    void deletesetmeal(Long id);

    @Select("select * from sky_take_out.setmeal where id = #{id}")
    Setmeal getsetmealById(Long id);


    void update(Setmeal setmeal);

    @Update("update sky_take_out.setmeal set status = #{status} where id = #{id}")
    void startOrStop(Integer status, Long id);

    @Select("select * from sky_take_out.setmeal where category_id = #{categoryId}")
    List<SetmealVO> getsetmealListById(Long categoryId);

    /**
     * 根据条件统计套餐数量
     * @param map
     * @return
     */
    Integer countByMap(Map map);
}
