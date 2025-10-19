package com.example.messagemod;

import com.example.messagemod.proto.MessageProto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProtobufRoundTripTest {
    @Test
    void roundTrip() throws Exception {
        var msg = MessageProto.Message.newBuilder().setText("Hello").build();
        byte[] bytes = msg.toByteArray();
        var parsed = MessageProto.Message.parseFrom(bytes);
        assertThat(parsed.getText()).isEqualTo("Hello");
    }
}

