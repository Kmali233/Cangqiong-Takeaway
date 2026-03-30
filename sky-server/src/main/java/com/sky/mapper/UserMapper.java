package com.sky.mapper;

import com.sky.entity.Dish;
import com.sky.entity.User;
import com.sky.vo.DishVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper {

    /**
     * 根据openid查询用户
     * @param openid
     * @return
     */
    @Select("select * from user where openid = #{openid}")
    User getByOpenid(String openid);

    /**
     * 插入用户数据
     * @param user
     */
    void insert(User user);

    @Select("select * from dish where id = #{categoryId}")
    Dish getDishbyId(Long categoryId);


    @Select("select * from dish where category_id = #{categoryId}")
    List<DishVO> listById(Long categoryId);

    @Select("select * from user where id = #{userId}")
    User getById(Long userId);


    Integer countByMap(Map map);
}
