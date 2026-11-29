package com.dshbank.chat;

import java.util.UUID;

/**
 * 聊天栏金额输入会话。
 */
public class ChatInput {

    public enum Action {
        DEPOSIT,
        WITHDRAW,
        LOAN_AMOUNT
    }

    private final UUID uuid;
    private final Action action;
    private final long expireAt;

    public ChatInput(UUID uuid, Action action, long ttlMillis) {
        this.uuid = uuid;
        this.action = action;
        this.expireAt = System.currentTimeMillis() + Math.max(1000L, ttlMillis);
    }

    public UUID getUuid() {
        return uuid;
    }

    public Action getAction() {
        return action;
    }

    public boolean expired() {
        return System.currentTimeMillis() > expireAt;
    }
}
