package com.holidaydessert.service;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class HighConcurrencyService {

    private final ConcurrentLinkedQueueService concurrentLinkedQueueService;

    private final ConcurrentListService concurrentListService;

    private final ConcurrentSemaphoreService concurrentSemaphoreService;

    private final LockService lockService;

    // =============================================
    // 初始化票池
    // =============================================
    public String initLinkedQueueTickets(int ticketCount) {
        return concurrentLinkedQueueService.init(ticketCount);
    }
    
    public String initListTickets(int ticketCount) {
        return concurrentListService.init(ticketCount);
    }

    // =============================================
    // 搶票（並發呼叫）
    // =============================================
    public String concurrentLinkedQueueTickets() {
        return concurrentLinkedQueueService.shakedown();
    }
    
    public String concurrentListTickets() {
        return concurrentListService.shakedown();
    }

    // =============================================
    // 查詢剩餘票數
    // =============================================
    public int linkedQueueRemainCount() {
        return concurrentLinkedQueueService.remainCount();
    }
    
    public int listRemainCount() {
        return concurrentListService.remainCount();
    }

    // =============================================
    // Semaphore
    // =============================================
    public String semaphoreTest(int clientTotal, int threadTotal) throws Exception {
        return concurrentSemaphoreService.execute(clientTotal, threadTotal);
    }

    // =============================================
    // Lock vs Synchronized
    // =============================================
    public String lockVsSyncTest(int temp) {
        return lockService.execute(temp);
    }
    
}