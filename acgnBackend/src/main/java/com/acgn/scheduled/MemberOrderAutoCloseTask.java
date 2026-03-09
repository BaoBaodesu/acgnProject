package com.acgn.scheduled;

import com.acgn.service.member.MemberOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MemberOrderAutoCloseTask {

    private final MemberOrderService memberOrderService;

    @Scheduled(cron = "0 * * * * ?")
    public void autoCloseExpiredPendingOrders() {
        int updated = memberOrderService.autoCloseExpiredOrders();
        if (updated > 0) {
            log.info("member order auto close task finished, updated={}", updated);
        }
    }
}

