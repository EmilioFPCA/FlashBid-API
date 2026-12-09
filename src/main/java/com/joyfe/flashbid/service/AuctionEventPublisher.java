package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.AuctionUpdateEvent;
import com.joyfe.flashbid.dto.WalletUpdateEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class AuctionEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public AuctionEventPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Emite la actualización tanto a la sala concreta (/topic/auctions/{id})
     * como al canal general del catálogo (/topic/auctions).
     */
    public void publish(AuctionUpdateEvent event) {
        messagingTemplate.convertAndSend("/topic/auctions/" + event.auctionId(), event);
        messagingTemplate.convertAndSend("/topic/auctions", event);
    }

    /**
     * Notifica al usuario en tiempo real cualquier cambio en su saldo disponible o retenido
     * a través del canal /topic/users/{userId}/wallet.
     */
    public void publishWalletUpdate(WalletUpdateEvent event) {
        messagingTemplate.convertAndSend("/topic/users/" + event.userId() + "/wallet", event);
    }
}
