package com.acgn.service.portal;

import com.acgn.common.Result;
import com.acgn.dto.CarouselItemDTO;
import com.acgn.dto.PageResult;
import com.acgn.vo.CarouselItemVO;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface HomeCarouselService {

    List<CarouselItemVO> getCarouselList(Long configId);

    PageResult<CarouselItemVO> getCarouselPage(Long configId, Integer page, Integer pageSize);

    void moveCarouselItem(Long id, String direction);

    CarouselItemVO addCarouselItem(CarouselItemDTO dto);

    CarouselItemVO updateCarouselItem(CarouselItemDTO dto);

    void deleteCarouselItem(Long id);

    void sortCarouselItems(List<Long> ids);

    void toggleEnabled(Long id);

    CarouselItemVO getCarouselDetail(Long id);

    CarouselItemVO duplicateCarouselItem(Long id);

    String uploadImage(MultipartFile file, String category);

    Result getImageLibrary(Integer page, Integer pageSize, String category);

    Result getCarouselStats(Long configId, String startDate, String endDate);

    void recordClick(Long id);

    void recordExposure(Long id);

    List<CarouselItemVO> getActiveCarouselList(Long configId);
}
