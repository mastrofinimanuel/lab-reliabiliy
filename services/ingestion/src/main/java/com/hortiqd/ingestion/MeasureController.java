package com.hortiqd.ingestion;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;

@RestController
@RequestMapping
public class MeasureController {

    private final MeasureService service;

    public MeasureController(MeasureService service) {
        this.service = service;
    }

    @PostMapping("/measures")
    @RateLimiter(name = "ingestion")
    @Bulkhead(name = "ingestion", type = Bulkhead.Type.SEMAPHORE)
    public ResponseEntity<MeasureReceipt> ingest(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody MeasureRequest request) {

        MeasureReceipt receipt = service.ingest(idempotencyKey, request);

        return ResponseEntity
                .status(receipt.duplicate() ? HttpStatus.OK : HttpStatus.CREATED)
                .body(receipt);
    }
}