package com.example.notificationservice.event;

import java.util.UUID;

/**
 * Событие, содержащее информацию об изменении пользовательского аккаунта.
 *
 * @param eventId уникальный идентификатор события
 * @param email адрес электронной почты пользователя
 * @param operation тип операции с аккаунтом
 */
public record UserEvent(
        UUID eventId,
        String email,
        Operation operation
) {

    /**
     * Тип операции, выполненной с пользовательским аккаунтом.
     */
    public enum Operation {

        /** Аккаунт создан. */
        CREATED,

        /** Аккаунт удалён. */
        DELETED
    }
}