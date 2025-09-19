package com.dablu.dto;

import java.util.List;

public record SettlementRequest(
    Long adminId,
    List<Payer> payerList,
    Long settledBy,
    Long timestamp
) {
    public record Payer(
        Long senderId,
        String sender,
        Long receiverId,
        String receiver,
        Double amount
    ) {}
}