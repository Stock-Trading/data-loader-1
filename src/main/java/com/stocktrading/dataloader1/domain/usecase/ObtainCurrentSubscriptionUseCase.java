package com.stocktrading.dataloader1.domain.usecase;

import com.stocktrading.dataloader1.domain.exception.ObtainSubscriptionUseCaseException;
import com.stocktrading.dataloader1.domain.model.FinancialInstrumentModel;
import com.stocktrading.dataloader1.domain.model.SubscriptionModel;
import com.stocktrading.dataloader1.domain.ports.FinancialInstrumentRepository;
import com.stocktrading.dataloader1.domain.ports.SubscriptionManagerClient;
import com.stocktrading.dataloader1.domain.service.FinancialInstrumentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class ObtainCurrentSubscriptionUseCase {

    private final SubscriptionManagerClient subscriptionManagerClient;
    private final FinancialInstrumentRepository financialInstrumentRepository;
    private final FinancialInstrumentService financialInstrumentService;

    public ObtainCurrentSubscriptionUseCase(SubscriptionManagerClient subscriptionManagerClient,
                                            FinancialInstrumentRepository financialInstrumentRepository,
                                            FinancialInstrumentService financialInstrumentService) {
        this.subscriptionManagerClient = subscriptionManagerClient;
        this.financialInstrumentRepository = financialInstrumentRepository;
        this.financialInstrumentService = financialInstrumentService;
    }

    @Scheduled(fixedDelay = 5000)
    @Async
    public void obtainSubscription() {
        SubscriptionModel model;
        try {
            model = subscriptionManagerClient.getSubscription();
            log.info("Current subscription: {}", model.toString());
        } catch (RuntimeException e) {
            log.error("Obtaining a subscription failed with {}, message: {}", e.getClass(), e.getMessage());
            throw new ObtainSubscriptionUseCaseException("Obtaining a subscription failed");
        }
        try {
            checkForChange(model);
        } catch (RuntimeException e) {
            log.error("Checking for change in subscription failed with {}, message: {}", e.getClass(), e.getMessage());
            throw new ObtainSubscriptionUseCaseException("Checking for change in current subscription failed");
        }

    }

    /**
     * Synchronizes the currently subscribed financial instruments with the latest subscription.
     * Instruments present in the repository but absent from the latest subscription are
     * unsubscribed by symbol, while instruments in the latest subscription that are not yet
     * present in the repository are subscribed.
     *
     * @param latestSubscription the most recently obtained subscription containing the
     *                           instruments that should currently be subscribed
     */
    private void checkForChange(SubscriptionModel latestSubscription) {
        List<FinancialInstrumentModel> oldFIs = financialInstrumentRepository.findAll();
        List<FinancialInstrumentModel> newFIs = latestSubscription.financialInstrumentModelList();

        oldFIs.stream()
                .filter(fi -> !newFIs.contains(fi))
                .forEach(fi -> financialInstrumentService.unsubscribeFromTheInstrumentBySymbol(
                        fi.symbol()));

        newFIs.stream()
                .filter(fi -> !oldFIs.contains(fi))
                .forEach(financialInstrumentService::subscribeToTheInstrument);
    }

}
