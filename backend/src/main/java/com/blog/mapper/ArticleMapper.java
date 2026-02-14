package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.entity.Article;
import com.blog.vo.ArticleVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ArticleMapper extends BaseMapper<Article> {
    IPage<ArticleVO> selectArticlePage(Page<?> page, @Param("keyword") String keyword, 
                                        @Param("categoryId") Long categoryId, 
                                        @Param("userId") Long userId,
                                        @Param("status") Integer status);
    
    ArticleVO selectArticleVOById(@Param("id") Long id);
    
    List<ArticleVO> searchArticles(@Param("keyword") String keyword);
}
