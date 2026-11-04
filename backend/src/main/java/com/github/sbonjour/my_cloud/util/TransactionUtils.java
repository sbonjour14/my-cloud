package com.github.sbonjour.my_cloud.util;

import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronization;

/**
 * Utility methods for working with Spring transactions.
 * This class cannot be instantiated.
 */
public final class TransactionUtils {

    private TransactionUtils() {
    }

    /**
     * Runs an action once the current transaction has been committed.
     * If no transaction is active, the action runs immediately.
     * If the transaction is rolled back, the action never runs.
     *
     * @param action the action to run
     */
    public static void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            action.run();
                        }
                    });
        } else {
            action.run(); // no transaction: run directly
        }
    }
}