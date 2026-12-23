package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.vates.server.common.ApiException;
import com.vates.server.common.SlugUtil;
import com.vates.server.entity.Article;
import com.vates.server.entity.Label;
import com.vates.server.entity.Sort;
import com.vates.server.mapper.ArticleMapper;
import com.vates.server.mapper.LabelMapper;
import com.vates.server.mapper.SortMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 分类与标签域：前台分类树、后台分类/标签维护及文章关联清理。
 */
@Service
public class TaxonomyService {

    private final SortMapper sortMapper;
    private final LabelMapper labelMapper;
    private final ArticleMapper articleMapper;

    public TaxonomyService(SortMapper sortMapper, LabelMapper labelMapper, ArticleMapper articleMapper) {
        this.sortMapper = sortMapper;
        this.labelMapper = labelMapper;
        this.articleMapper = articleMapper;
    }

    /** 分类信息（含分类文章数、标签及标签文章数），按 priority 升序 */
    public List<Sort> getSortInfo() {
        List<Sort> sorts = sortMapper.selectList(new QueryWrapper<Sort>().orderByAsc("priority"));
        List<Label> labels = labelMapper.selectList(new QueryWrapper<Label>().orderByAsc("id"));
        fillArticleCounts(sorts, labels);
        return sorts;
    }

    /** 分类与标签（后台文章编辑用），同时补齐文章数，统计口径与前台列表一致 */
    public Map<String, Object> listSortAndLabel() {
        List<Sort> sorts = sortMapper.selectList(new QueryWrapper<Sort>().orderByAsc("priority"));
        List<Label> labels = labelMapper.selectList(new QueryWrapper<Label>().orderByAsc("id"));
        fillArticleCounts(sorts, labels);
        Map<String, Object> data = new HashMap<>();
        data.put("sorts", sorts);
        data.put("labels", labels);
        return data;
    }

    /**
     * 按分类/标签统计已发布文章数，口径与 ArticleController.queryPublicArticles 一致：
     * 只统计 view_status=1 的文章，避免前台分类/标签计数大于文章列表 total。
     */
    private void fillArticleCounts(List<Sort> sorts, List<Label> labels) {
        Map<Long, List<Label>> labelMap = labels.stream().collect(Collectors.groupingBy(Label::getSortId));
        // 只 select 单列时，该列为 NULL 的行会被 MyBatis 映射成 null 元素，这里统一剔除；
        // 改为 SQL GROUP BY 聚合，避免把整表文章行拉到应用层计数
        Map<Long, Long> sortCounts = countPublishedBy("sort_id");
        Map<Long, Long> labelCounts = countPublishedBy("label_id");

        for (Sort sort : sorts) {
            sort.setCountOfSort(sortCounts.getOrDefault(sort.getId(), 0L).intValue());
            List<Label> sortLabels = labelMap.getOrDefault(sort.getId(), new ArrayList<>());
            for (Label label : sortLabels) {
                label.setCountOfLabel(labelCounts.getOrDefault(label.getId(), 0L).intValue());
            }
            sort.setLabels(sortLabels);
        }
    }

    private Map<Long, Long> countPublishedBy(String groupColumn) {
        return countMap(articleMapper.selectMaps(new QueryWrapper<Article>()
                .select(groupColumn, "COUNT(*) AS total")
                .eq("view_status", true)
                .isNotNull(groupColumn)
                .groupBy(groupColumn)), groupColumn);
    }

    public void saveSort(Sort sort) {
        sort.setId(null);
        sort.setSlug(resolveSortSlug(sort.getSlug(), sort.getSortName(), null));
        sort.setCreateTime(new Date());
        sortMapper.insert(sort);
    }

    public void updateSort(Sort sort) {
        if (sort.getId() == null || sortMapper.selectById(sort.getId()) == null) {
            throw new ApiException("分类不存在！");
        }
        sort.setSlug(resolveSortSlug(sort.getSlug(), sort.getSortName(), sort.getId()));
        sortMapper.updateById(sort);
    }

    @Transactional
    public void deleteSort(Long id) {
        sortMapper.deleteById(id);
        // 同步清理：该分类下的标签删除，文章分类置空
        labelMapper.delete(new QueryWrapper<Label>().eq("sort_id", id));
        List<Article> articles = articleMapper.selectList(new QueryWrapper<Article>().eq("sort_id", id));
        for (Article article : articles) {
            article.setSortId(null);
            articleMapper.updateById(article);
        }
    }

    public void saveLabel(Label label) {
        label.setId(null);
        label.setSlug(resolveLabelSlug(label.getSlug(), label.getLabelName(), null));
        label.setCreateTime(new Date());
        labelMapper.insert(label);
    }

    public void updateLabel(Label label) {
        if (label.getId() == null || labelMapper.selectById(label.getId()) == null) {
            throw new ApiException("标签不存在！");
        }
        label.setSlug(resolveLabelSlug(label.getSlug(), label.getLabelName(), label.getId()));
        labelMapper.updateById(label);
    }

    @Transactional
    public void deleteLabel(Long id) {
        labelMapper.deleteById(id);
        List<Article> articles = articleMapper.selectList(new QueryWrapper<Article>().eq("label_id", id));
        for (Article article : articles) {
            article.setLabelId(null);
            articleMapper.updateById(article);
        }
    }

    /** 分类 slug：手填优先，留空按分类名生成拼音，冲突追加 -2/-3 */
    private String resolveSortSlug(String rawSlug, String name, Long excludeId) {
        String base = baseSlug(rawSlug, name);
        String candidate = base;
        int index = 2;
        while (true) {
            QueryWrapper<Sort> wrapper = new QueryWrapper<Sort>().eq("slug", candidate);
            if (excludeId != null) {
                wrapper.ne("id", excludeId);
            }
            if (sortMapper.selectCount(wrapper) == 0) {
                return candidate;
            }
            candidate = base + "-" + index;
            index++;
        }
    }

    /** 标签 slug：手填优先，留空按标签名生成拼音，冲突追加 -2/-3 */
    private String resolveLabelSlug(String rawSlug, String name, Long excludeId) {
        String base = baseSlug(rawSlug, name);
        String candidate = base;
        int index = 2;
        while (true) {
            QueryWrapper<Label> wrapper = new QueryWrapper<Label>().eq("slug", candidate);
            if (excludeId != null) {
                wrapper.ne("id", excludeId);
            }
            if (labelMapper.selectCount(wrapper) == 0) {
                return candidate;
            }
            candidate = base + "-" + index;
            index++;
        }
    }

    /** 手填 slug 非法时直接提示；留空时按名称自动转拼音 */
    private String baseSlug(String rawSlug, String name) {
        if (rawSlug != null && !rawSlug.trim().isEmpty()) {
            String manual = SlugUtil.fromManual(rawSlug);
            if (manual == null) {
                throw new ApiException("地址只支持小写字母、数字和连字符");
            }
            return manual;
        }
        return SlugUtil.fromTitle(name);
    }

    /** 把 GROUP BY 查询结果转成 {分组 id: 数量} */
    private Map<Long, Long> countMap(List<Map<String, Object>> rows, String keyColumn) {
        Map<Long, Long> result = new HashMap<>();
        if (rows == null) {
            return result;
        }
        for (Map<String, Object> row : rows) {
            Object key = row.get(keyColumn);
            Object total = row.get("total");
            if (key instanceof Number && total instanceof Number) {
                result.put(((Number) key).longValue(), ((Number) total).longValue());
            }
        }
        return result;
    }
}
