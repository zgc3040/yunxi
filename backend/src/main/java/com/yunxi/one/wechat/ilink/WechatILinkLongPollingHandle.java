package com.yunxi.one.wechat.ilink;

import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

public class WechatILinkLongPollingHandle implements AutoCloseable {

    private final AtomicBoolean running;
    private final Future<?> future;

    WechatILinkLongPollingHandle(AtomicBoolean running, Future<?> future) {
        this.running = running;
        this.future = future;
    }

    public boolean isRunning() {
        return running.get() && !future.isDone();
    }

    public void stop() {
        running.set(false);
        future.cancel(true);
    }

    @Override
    public void close() {
        stop();
    }
}
