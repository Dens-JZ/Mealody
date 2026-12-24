package com.djz.mealody.recipe.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.djz.mealody.recipe.entity.Recipe;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RecipeMapper extends BaseMapper<Recipe> {
}
