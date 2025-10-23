// src/main/java/com/acgn/service/impl/anime/TxCallbacks.java
package com.acgn.service.impl.anime;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class TxCallbacks {
    public void runAfterCommit(Runnable task) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            // 不在事务中，直接执行
            try { task.run(); } catch (Exception ignored) {}
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try { task.run(); } catch (Exception ignored) {}
            }
        });
    }
}
