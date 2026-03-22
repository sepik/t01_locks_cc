package ua.telesens.o320.ai.t01.application;

import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.CreateTransactionRequest;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.TransactionSummary;

public interface TransactionServicePort {

    void clean(int accounts);

    CreateResult create(CreateTransactionRequest request);

    TransactionSummary summary();
}
