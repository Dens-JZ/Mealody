package com.djz.mealody.recipe.dto;

/** 食材行（12）：group 取 肉蛋水产 / 蔬菜豆品 / 调料辅料 */
public record Ingredient(String name, String amount, String group) {
}
