package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.AuctionUpdateEvent;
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
}
