package ua.telesens.o320.ai.t01.infrastructure.adapter.web;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ua.telesens.o320.ai.t01.application.CreateResult;
import ua.telesens.o320.ai.t01.application.TransactionServicePort;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.TransactionApi;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.CleanRequest;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.CreateTransactionRequest;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.CreateTransactionResponse;
import ua.telesens.o320.ai.t01.infrastructure.adapter.agent.api.dto.TransactionSummary;

@RestController
@RequiredArgsConstructor
public class TransactionController implements TransactionApi {

    private final TransactionServicePort service;

    @Override
    public ResponseEntity<Void> transactionsClean(CleanRequest cleanRequest) {
        service.clean(cleanRequest.getAccounts());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<CreateTransactionResponse> transactionsCreate(CreateTransactionRequest createTransactionRequest) {
        CreateResult result = service.create(createTransactionRequest);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateTransactionResponse(result.tranId(), result.attempts()));
    }

    @Override
    public ResponseEntity<TransactionSummary> transactionsSummary() {
        return ResponseEntity.ok(service.summary());
    }
}
