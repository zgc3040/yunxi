package com.yunxi.one.wechat.ilink;

import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

public class WechatILinkTypingHandle implements AutoCloseable {

    static final WechatILinkTypingHandle NOOP = new WechatILinkTypingHandle(
            new AtomicBoolean(false), null, () -> {
            });

    private final AtomicBoolean running;
    private final Future<?> future;
    private final Runnable stopAction;

    WechatILinkTypingHandle(AtomicBoolean running, Future<?> future, Runnable stopAction) {
        this.running = running;
        this.future = future;
        this.stopAction = stopAction;
    }

    public boolean isRunning() {
        return running.get() && (future == null || !future.isDone());
    }

    public void stop() {
        if (!running.getAndSet(false)) {
            return;
        }
        if (future != null) {
            future.cancel(true);
        }
        stopAction.run();
    }

    @Override
    public void close() {
        stop();
    }
}
