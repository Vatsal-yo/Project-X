package com.fooddispatch.concurrency;

import com.fooddispatch.enums.OrderStatus;
import com.fooddispatch.repository.OrderRepository;

public class KitchenWorker implements Runnable {

    private final WorkQueue<Long> kitchenQueue;
    private final WorkQueue<Long> deliveryQueue;
    private final OrderRepository orders;

    public KitchenWorker(WorkQueue<Long> kitchenQueue, WorkQueue<Long> deliveryQueue, OrderRepository orders) {
        this.kitchenQueue = kitchenQueue;
        this.deliveryQueue = deliveryQueue;
        this.orders = orders;
    }

    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Long id = kitchenQueue.take();
                if (id == null) {
                    break;
                
                }orders.updateStatus(id, OrderStatus.PREPARING);
                System.out.println("[Kitchen] Preparing order #" + id + "...");
                Thread.sleep(5000);
                orders.updateStatus(id, OrderStatus.READY_FOR_PICKUP);
                System.out.println("[Kitchen] Order #" + id + " is ready for pickup.");
                deliveryQueue.put(id);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                System.out.println("[Kitchen] Could not process order: " + e.getMessage());
            }
        }
    }
}
