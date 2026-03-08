package com.acgn.controller;

import com.acgn.entity.Tag;
import com.acgn.service.tag.ContentTagService;
import com.acgn.service.tag.TagService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tag")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;
    private final ContentTagService contentTagService;

    @GetMapping
    public List<Tag> list() {
        return tagService.listAllOrdered();
    }

    /** 按内容类型列出标签，用于用户端筛选。contentType 如 5=游戏 */
    @GetMapping("/list")
    public List<Tag> listByContentType(@RequestParam(required = false) Integer contentType) {
        if (contentType != null) {
            return tagService.listByContentType(contentType);
        }
        return tagService.listAllOrdered();
    }

    @PostMapping
    public Tag create(@RequestBody TagRequest req) {
        return tagService.createTag(req.getName());
    }

    @PutMapping("/{id:\\d+}")
    public Tag update(@PathVariable Long id, @RequestBody TagRequest req) {
        return tagService.updateTagName(id, req.getName());
    }

    @DeleteMapping("/{id:\\d+}")
    public boolean delete(@PathVariable Long id) {
        contentTagService.removeByTagId(id);
        return tagService.deleteTag(id);
    }

    @Data
    public static class TagRequest {
        private String name;
    }
}
