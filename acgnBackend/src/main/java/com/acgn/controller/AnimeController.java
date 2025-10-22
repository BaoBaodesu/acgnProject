// controller/AnimeController.java
package com.acgn.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acgn.entity.Anime;
import com.acgn.entity.AnimeDetail;
import com.acgn.service.anime.AnimeService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/anime")
@RequiredArgsConstructor
public class AnimeController {

    private final AnimeService animeService;

    @PostMapping
    public Long create(@RequestBody CreateAnimeReq req) {
        Anime a = req.toAnime();
        AnimeDetail d = req.toDetail();
        return animeService.createWithContent(a, d, req.getTitle(), req.getCoverUrl(), req.getStatus(), req.getRegion());
    }

    @PutMapping("/{id}")
    public boolean update(@PathVariable Long id, @RequestBody UpdateAnimeReq req) {
        Anime a = req.toAnime(); a.setId(id);
        AnimeDetail d = req.toDetail();
        return animeService.updateWithDetail(a, d, req.getTitle(), req.getCoverUrl(), req.getStatus(), req.getRegion());
    }

    @GetMapping("/{id}")
    public AnimeWithDetail get(@PathVariable Long id) {
        Anime base = animeService.getById(id);
        AnimeDetail detail = animeService.getDetail(id);
        AnimeWithDetail vo = new AnimeWithDetail();
        vo.setBase(base); vo.setDetail(detail);
        return vo;
    }

    @GetMapping
    public Page<Anime> page(@RequestParam(defaultValue = "1") long pageNum,
                            @RequestParam(defaultValue = "10") long pageSize,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Integer status,
                            @RequestParam(required = false) String region) {
        return animeService.pageQuery(new Page<Anime>(pageNum, pageSize), keyword, status, region);
    }

    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return animeService.removeAll(id);
    }

    @Data
    public static class CreateAnimeReq {
        private String title; private String coverUrl; private Integer status; private String region;
        private String titleCn; private String titleJp; private String titleEn;
        private String type; private Integer totalEpisodes; private String releaseDate; // yyyy-MM-dd

        private String summary; private String director; private String producer;
        private String studio; private String mainCharacters; private String mainCv; private String tags;

        public Anime toAnime() {
            Anime a = new Anime();
            a.setTitleCn(titleCn); a.setTitleJp(titleJp); a.setTitleEn(titleEn);
            a.setType(type); a.setTotalEpisodes(totalEpisodes); a.setRegion(region); a.setStatus(status);
            if (releaseDate != null && !releaseDate.trim().isEmpty()) {
                a.setReleaseDate(java.time.LocalDate.parse(releaseDate));
            }
            return a;
        }
        public AnimeDetail toDetail() {
            AnimeDetail d = new AnimeDetail();
            d.setSummary(summary); d.setDirector(director); d.setProducer(producer);
            d.setStudio(studio); d.setMainCharacters(mainCharacters); d.setMainCv(mainCv); d.setTags(tags);
            return d;
        }
    }
    public static class UpdateAnimeReq extends CreateAnimeReq {}

    @Data
    public static class AnimeWithDetail {
        private Anime base;
        private AnimeDetail detail;
    }
}
