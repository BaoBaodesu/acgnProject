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
