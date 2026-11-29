package com.stocktrading.dataloader1.domain.usecase;

import com.stocktrading.dataloader1.domain.exception.CheckInOfDataLoaderException;
import com.stocktrading.dataloader1.domain.service.DataLoaderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RegularCheckInOfDataLoaderUseCase {

    private final DataLoaderService dataLoaderService;

    public RegularCheckInOfDataLoaderUseCase(DataLoaderService dataLoaderService) {
        this.dataLoaderService = dataLoaderService;
    }

    @Scheduled(fixedDelay = 1000)
    @Async
    public void checkInRegularly() {
        try {
            dataLoaderService.checkInDataLoaderToSubscriptionManager();
        } catch (RuntimeException e) {
            log.error("Checking in of this Data Loader instance failed with {}, message: {}", e.getClass(), e.getMessage());
            throw new CheckInOfDataLoaderException("Checking in failed");
        }
    }

}
