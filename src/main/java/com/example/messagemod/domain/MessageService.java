package com.example.messagemod.domain;

import java.util.UUID;

public interface MessageService {
    Result handle(UUID playerId, byte[] payload);

    enum Reason { OK, INVALID_PROTOBUF, EMPTY, RATE_LIMITED, INTERNAL_ERROR }
    record Result(boolean accepted, Reason reason) {
        public static Result ok() {
            return new Result(true, Reason.OK);
        }
        public static Result fail(Reason r) {
            return new Result(false, r);
        }
    }
}
