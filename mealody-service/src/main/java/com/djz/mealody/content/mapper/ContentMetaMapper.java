package com.djz.mealody.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.djz.mealody.content.entity.ContentMeta;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ContentMetaMapper extends BaseMapper<ContentMeta> {

    /** 原子自增，避免并发覆盖 */
    @Update("UPDATE content_meta SET content_version = content_version + 1 WHERE id = 1")
    int bumpVersion();
}
