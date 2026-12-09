package com.joyfe.flashbid.dto;

import java.math.BigDecimal;

public record WalletUpdateEvent(
        Long userId,
        BigDecimal balance,
        BigDecimal reservedBalance,
        String reason
) {
}
