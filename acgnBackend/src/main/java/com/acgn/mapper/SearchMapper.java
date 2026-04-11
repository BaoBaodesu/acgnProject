package com.acgn.mapper;

import com.acgn.dto.search.ContentCardVO;
import com.acgn.dto.search.UserCardVO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SearchMapper {

    List<ContentCardVO> searchContent(@Param("q") String keyword,
                                      @Param("contentType") Integer contentType,
                                      @Param("sort") String sort,
                                      @Param("timeRange") String timeRange,
                                      @Param("titleWeight") double titleWeight,
                                      @Param("creatorWeight") double creatorWeight,
                                      @Param("tagWeight") double tagWeight,
                                      @Param("offset") int offset,
                                      @Param("size") int size);

    Long countContent(@Param("q") String keyword,
                      @Param("contentType") Integer contentType,
                      @Param("timeRange") String timeRange,
                      @Param("titleWeight") double titleWeight,
                      @Param("creatorWeight") double creatorWeight,
                      @Param("tagWeight") double tagWeight);

    List<ContentCardVO> searchContentExpanded(@Param("q") String keyword,
                                              @Param("contentType") Integer contentType,
                                              @Param("sort") String sort,
                                              @Param("timeRange") String timeRange,
                                              @Param("titleWeight") double titleWeight,
                                              @Param("creatorWeight") double creatorWeight,
                                              @Param("tagWeight") double tagWeight,
                                              @Param("offset") int offset,
                                              @Param("size") int size);

    Long countContentExpanded(@Param("q") String keyword,
                              @Param("contentType") Integer contentType,
                              @Param("timeRange") String timeRange,
                              @Param("titleWeight") double titleWeight,
                              @Param("creatorWeight") double creatorWeight,
                              @Param("tagWeight") double tagWeight);

    List<UserCardVO> searchUsers(@Param("q") String keyword,
                                 @Param("offset") int offset,
                                 @Param("size") int size);

    Long countUsers(@Param("q") String keyword);

    List<String> suggestKeywords(@Param("q") String keyword,
                                 @Param("limit") int limit);
}
