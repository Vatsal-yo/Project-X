package com.fooddispatch.concurrency;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Small monitor-based queue demonstrating synchronized, wait() and notifyAll().
 */
public class WorkQueue<T> {

    private final Queue<T> queue = new LinkedList<>();
    private boolean closed = false;

    public synchronized void put(T item) {
        if (closed) {
            throw new IllegalStateException("Queue is closed.");
        
        }queue.add(item);
        notifyAll();
    }

    public synchronized T take() throws InterruptedException {
        while (queue.isEmpty() && !closed) {
            wait();
        
        }return queue.poll();
    }

    public synchronized void close() {
        closed = true;
        notifyAll();
    }

    public synchronized boolean isClosed() {
        return closed;
    }

    public synchronized boolean isEmpty() {
        return queue.isEmpty();
    }
}
