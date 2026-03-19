package com.sky.controller.user;

import com.sky.entity.Dish;
import com.sky.result.Result;
import com.sky.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("userDishController")
@RequestMapping("/user/dish")
@Slf4j
@Api(tags = "C端菜品接口")
public class DishController {

    @Autowired
    private UserService userService;

//    @GetMapping("/list")
//    @ApiOperation("获取当前用户所收藏的菜品")
//    public Result<Dish> getDishList(Long categoryId) {
////        Dish dish = userService.list(categoryId);
//
//
//        return Result.success(dish);
//    }
}
