package com.jsnws.server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jsnws.server.entity.Article;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ArticleMapper extends BaseMapper<Article> {

    /**
     * 每个分类取前 6 篇可见文章（置顶优先、发布时间倒序），供首页分类文章流使用。
     * 在数据库侧完成裁剪，避免把整张文章表（含正文）全部加载到应用层。
     */
    @Select("SELECT * FROM (SELECT a.*, ROW_NUMBER() OVER (PARTITION BY a.sort_id " +
            "ORDER BY a.is_top DESC, a.create_time DESC) AS rn " +
            "FROM article a WHERE a.view_status = 1) t WHERE t.rn <= 6")
    List<Article> listTopPerSort();
}
