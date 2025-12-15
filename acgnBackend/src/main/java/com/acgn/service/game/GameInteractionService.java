package com.acgn.service.game;

import com.acgn.dto.PageResult;
import com.acgn.dto.game.GameInteractionStateDTO;
import com.acgn.dto.game.MyGameItemDTO;

public interface GameInteractionService {

    boolean toggleLike(long uid, long contentId);

    boolean toggleDislike(long uid, long contentId);

    boolean toggleLibrary(long uid, long contentId);

    boolean toggleWishlist(long uid, long contentId);

    GameInteractionStateDTO getInteractionState(long uid, long contentId);

    PageResult<MyGameItemDTO> pageMyLibrary(long uid, int pageNo, int pageSize);

    PageResult<MyGameItemDTO> pageMyWishlist(long uid, int pageNo, int pageSize);
}
