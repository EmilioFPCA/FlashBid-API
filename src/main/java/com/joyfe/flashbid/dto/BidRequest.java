package com.joyfe.flashbid.dto;

import java.math.BigDecimal;

// TODO: Cuando tengamos JWT, bidderId se obtendrá del token en lugar de venir en el body.
public record BidRequest(
        Long bidderId,
        BigDecimal amount
) {
}
