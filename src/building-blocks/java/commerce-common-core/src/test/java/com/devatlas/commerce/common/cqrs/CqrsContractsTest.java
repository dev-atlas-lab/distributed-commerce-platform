package com.devatlas.commerce.common.cqrs;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CqrsContractsTest {

    record SampleCommand(String name) implements Command<Unit> {
    }

    record SampleQuery(String id) implements Query<String> {
    }

    @Test
    void shouldExecuteCommandAndQueryHandlersCleanly() {
        CommandHandler<SampleCommand, Unit> cmdHandler = cmd -> {
            assertThat(cmd.name()).isEqualTo("create");
            return Unit.INSTANCE;
        };
        QueryHandler<SampleQuery, String> queryHandler = q -> "view:" + q.id();

        assertThat(cmdHandler.handle(new SampleCommand("create"))).isEqualTo(Unit.INSTANCE);
        assertThat(queryHandler.handle(new SampleQuery("42"))).isEqualTo("view:42");
    }
}
