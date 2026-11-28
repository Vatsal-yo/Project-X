package com.fooddispatch.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.fooddispatch.database.Database;
import com.fooddispatch.model.DeliveryPartner;

public class DeliveryRepository {

    public DeliveryPartner assignAvailable(long orderId) throws SQLException {
        String select = "SELECT partner_id,name,completed_deliveries FROM delivery_partners WHERE available=TRUE AND deleted_at IS NULL ORDER BY completed_deliveries,partner_id LIMIT 1";
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement p = c.prepareStatement(select); ResultSet r = p.executeQuery()) {
                if (!r.next()) {
                    c.rollback();
                    return null;
                }
                DeliveryPartner partner = new DeliveryPartner(r.getInt(1), r.getString(2), r.getInt(3));
                try (PreparedStatement u = c.prepareStatement("UPDATE delivery_partners SET available=FALSE WHERE partner_id=? AND available=TRUE AND deleted_at IS NULL")) {
                    u.setInt(1, partner.getId());
                    if (u.executeUpdate() != 1) {
                        c.rollback();
                        return null;
                    }
                }
                try (PreparedStatement d = c.prepareStatement("UPDATE deliveries SET partner_id=?,status='ASSIGNED' WHERE order_id=?")) {
                    d.setInt(1, partner.getId());
                    d.setLong(2, orderId);
                    if (d.executeUpdate() != 1) {
                        throw new SQLException("No delivery record for order #" + orderId);
                    }
                }
                c.commit();
                return partner;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public void complete(long orderId, int partnerId) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement("UPDATE delivery_partners SET available=TRUE,completed_deliveries=completed_deliveries+1 WHERE partner_id=?")) {
            p.setInt(1, partnerId);
            p.executeUpdate();
        }
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement("UPDATE deliveries SET status='DELIVERED' WHERE order_id=?")) {
            p.setLong(1, orderId);
            p.executeUpdate();
        }
    }

    public List<DeliveryPartner> findAll() throws SQLException {
        List<DeliveryPartner> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement("SELECT partner_id,name,completed_deliveries FROM delivery_partners ORDER BY partner_id"); ResultSet r = p.executeQuery()) {
            while (r.next()) {
                list.add(new DeliveryPartner(r.getInt(1), r.getString(2), r.getInt(3)));
        
            }}
        return list;
    }
}
