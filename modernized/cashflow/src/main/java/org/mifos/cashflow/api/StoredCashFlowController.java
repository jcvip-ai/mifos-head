package org.mifos.cashflow.api;

import jakarta.validation.Valid;
import org.mifos.cashflow.api.dto.SaveCashFlowRequest;
import org.mifos.cashflow.api.dto.SaveResponse;
import org.mifos.cashflow.api.dto.StoredCashFlowResponse;
import org.mifos.cashflow.service.CashFlowStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StoredCashFlowController {

    private final CashFlowStorageService storage;
    private final RequestMapper mapper;

    public StoredCashFlowController(CashFlowStorageService storage, RequestMapper mapper) {
        this.storage = storage;
        this.mapper = mapper;
    }

    @PostMapping("/cashflows")
    @ResponseStatus(HttpStatus.CREATED)
    public SaveResponse save(@Valid @RequestBody SaveCashFlowRequest r) {
        return new SaveResponse(storage.save(mapper.toData(r.cashFlowDetail())));
    }

    @GetMapping("/cashflows/{id}")
    public StoredCashFlowResponse get(@PathVariable Integer id) {
        return new StoredCashFlowResponse(storage.load(id));
    }
}
