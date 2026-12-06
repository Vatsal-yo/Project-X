package com.fooddispatch.concurrency;

import com.fooddispatch.enums.OrderStatus;
import com.fooddispatch.model.DeliveryPartner;
import com.fooddispatch.repository.DeliveryRepository;
import com.fooddispatch.repository.OrderRepository;

public class DeliveryWorker implements Runnable {

    private static final long DELIVERY_DELAY_MS = 10_000;

    private final WorkQueue<Long> queue;
    private final DeliveryRepository deliveries;
    private final OrderRepository orders;

    public DeliveryWorker(WorkQueue<Long> queue, DeliveryRepository deliveries, OrderRepository orders) {
        this.queue = queue;
        this.deliveries = deliveries;
        this.orders = orders;
    }

    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Long orderId = queue.take();
                if (orderId == null) {
                    break;
                
                }DeliveryPartner partner = null;
                while (partner == null) {
                    partner = deliveries.assignAvailable(orderId);
                    if (partner == null) {
                        if (queue.isClosed()) {
                            System.out.println("[Dispatch] No partner available. Order #" + orderId + " remains ready for pickup.");
                            return;
                        }
                        System.out.println("[Dispatch] No delivery partner available for order #" + orderId + ". Retrying shortly...");
                        Thread.sleep(2000);
                    }
                }
                orders.updateStatus(orderId, OrderStatus.OUT_FOR_DELIVERY);
                System.out.println("[Dispatch] Order #" + orderId + ": OUT FOR DELIVERY with " + partner.getName() + ".");
                Thread.sleep(DELIVERY_DELAY_MS);
                deliveries.complete(orderId, partner.getId());
                orders.updateStatus(orderId, OrderStatus.DELIVERED);
                System.out.println("[Dispatch] Order #" + orderId + " delivered by " + partner.getName() + ".");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                System.out.println("[Dispatch] Could not process delivery: " + e.getMessage());
            }
        }
    }
}
