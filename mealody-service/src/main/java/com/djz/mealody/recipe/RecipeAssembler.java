package com.djz.mealody.recipe;

import com.djz.mealody.recipe.dto.Ingredient;
import com.djz.mealody.recipe.dto.RecipeVO;
import com.djz.mealody.recipe.entity.Recipe;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Recipe 实体 ↔ RecipeVO 转换与 JSON 列解析（推荐、桌子等接口共用） */
@Component
@RequiredArgsConstructor
public class RecipeAssembler {

    private final ObjectMapper objectMapper;

    public RecipeVO toVO(Recipe r) {
        return new RecipeVO(
                r.getId(), r.getName(), r.getCuisineCode(), r.getDishType(),
                r.getMinutes(), r.getDifficulty(), r.getIntro(), r.getCoverImageUrl(), r.getEmoji(),
                parseIngredients(r.getIngredients()), parseStrings(r.getSteps()),
                r.getTips(), r.getPairing(),
                parseStrings(r.getTasteTags()), parseStrings(r.getHealthTags()), parseStrings(r.getAvoidTags()),
                r.getStatus(), r.getSortWeight(), r.getSource(),
                r.getCreatedAt(), r.getUpdatedAt());
    }

    public List<RecipeVO> toVOList(List<Recipe> list) {
        List<RecipeVO> out = new ArrayList<>();
        for (Recipe r : list) {
            out.add(toVO(r));
        }
        return out;
    }

    public List<String> parseStrings(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<Ingredient> parseIngredients(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Ingredient>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<Long> parseIds(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public String toJson(Object o) {
        try {
            return objectMapper.writeValueAsString(o);
        } catch (Exception e) {
            return "[]";
        }
    }

    public Object parseObject(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (Exception e) {
            return null;
        }
    }
}
