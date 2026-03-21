package com.sky.controller.user;

import com.sky.result.Result;
import com.sky.service.SetmealService;
import com.sky.vo.DishItemVO;
import com.sky.vo.SetmealVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController("userSetmealController")
@RequestMapping("/user/setmeal")
@Slf4j
@Api(tags = "C端套餐接口")
public class SetmealController {

    @Autowired
    private SetmealService setmealService;

    @GetMapping("/list")
    @ApiOperation("根据分类id查询套餐")
    @Cacheable(value = "setmealCache", key = "#categoryId")  // setmealCache::categoryId
    public Result<List<SetmealVO>> list(Long categoryId) {
        log.info("查询分类id为{}的套餐数据", categoryId);
        List<SetmealVO> list = setmealService.listById(categoryId);
        return Result.success(list);
    }


    @GetMapping("/dish/{id}")
    @ApiOperation("根据套餐id查询包含的菜品列表")
    public Result<List<DishItemVO>> getDishbyId(@PathVariable Long id) {
        log.info("查询套餐id为{}的菜品数据", id);
        List<DishItemVO> list = setmealService.getDishbyId(id);
        return Result.success(list);
    }
}
