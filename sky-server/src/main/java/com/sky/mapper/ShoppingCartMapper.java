package com.sky.mapper;

import com.sky.entity.ShoppingCart;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ShoppingCartMapper {
    /**
     * 添加购物车数据
     * @param shoppingCart
     */
    List<ShoppingCart> addShoppingCart(ShoppingCart shoppingCart);

    /**
     * 更新购物车数据，数量
     * @param shoppingcart
     */
    @Update("update shopping_cart set number = #{number} where id = #{id}")
    void updateNumberById(ShoppingCart shoppingcart);

    /**
     * 插入购物车数据
     */
    @Insert("insert into shopping_cart (name, user_id, dish_id, setmeal_id, dish_flavor, number, amount, image, create_time) " +
            " values (#{name},#{userId},#{dishId},#{setmealId},#{dishFlavor},#{number},#{amount},#{image},#{createTime})")
    void insert(ShoppingCart shoppingCart);

    /**
     * 根据用户id查询购物车数据
     */
    @Select("select * from shopping_cart where user_id = #{currentId}")
    List<ShoppingCart> list(Long currentId);

    /**
     * 清空当前用户购物车数据
     */
    @Delete("delete from shopping_cart where user_id = #{currentId}")
    void clean(Long currentId);

    /**
     * 删除一个购物车数据
     */
    @Delete("delete from shopping_cart where id = #{id}")
    void delete(Long id);

    /**
     * 根据用户id、菜品id或套餐id查询购物车数据
     */

    ShoppingCart getCartBYDishIdAndSetmealId(ShoppingCart shoppingCart);
}
