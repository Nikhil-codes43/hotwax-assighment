package com.ecommerce.servlet;

import com.ecommerce.model.Order;
import com.ecommerce.model.OrderItem;
import com.ecommerce.util.DatabaseUtil;
import com.ecommerce.util.JsonResponse;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrderServlet extends HttpServlet {
    private Gson gson;

    @Override
    public void init() throws ServletException {
        gson = new GsonBuilder().setDateFormat("yyyy-MM-dd HH:mm:ss").create();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();
        
        try {
            if (pathInfo == null || pathInfo.equals("/")) {
              
                List<Order> orders = getAllOrders();
                JsonResponse response = new JsonResponse(true, "Orders retrieved successfully", orders);
                resp.getWriter().write(gson.toJson(response));
            } else {
               
                String[] pathParts = pathInfo.split("/");
                int orderId = Integer.parseInt(pathParts[1]);
                Order order = getOrderById(orderId);
                
                if (order != null) {
                    JsonResponse response = new JsonResponse(true, "Order retrieved successfully", order);
                    resp.getWriter().write(gson.toJson(response));
                } else {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    JsonResponse response = new JsonResponse(false, "Order not found with ID: " + orderId);
                    resp.getWriter().write(gson.toJson(response));
                }
            }
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            JsonResponse response = new JsonResponse(false, "Invalid order ID format");
            resp.getWriter().write(gson.toJson(response));
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            JsonResponse response = new JsonResponse(false, "Database error: " + e.getMessage());
            resp.getWriter().write(gson.toJson(response));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try {
            BufferedReader reader = req.getReader();
            Order order = gson.fromJson(reader, Order.class);
            
        
            if (order.getCustomerName() == null || order.getCustomerName().trim().isEmpty()) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                JsonResponse response = new JsonResponse(false, "Customer name is required");
                resp.getWriter().write(gson.toJson(response));
                return;
            }

            int orderId = createOrder(order);
            order.setOrderId(orderId);
            
            resp.setStatus(HttpServletResponse.SC_CREATED);
            JsonResponse response = new JsonResponse(true, "Order created successfully", order);
            resp.getWriter().write(gson.toJson(response));
            
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            JsonResponse response = new JsonResponse(false, "Database error: " + e.getMessage());
            resp.getWriter().write(gson.toJson(response));
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            JsonResponse response = new JsonResponse(false, "Invalid request data: " + e.getMessage());
            resp.getWriter().write(gson.toJson(response));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.equals("/")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            JsonResponse response = new JsonResponse(false, "Order ID is required");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

     
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.equals("/")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            JsonResponse response = new JsonResponse(false, "Order ID is required");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

        try {
            String[] pathParts = pathInfo.split("/");
            int orderId = Integer.parseInt(pathParts[1]);
            
            boolean deleted = deleteOrder(orderId);
            
            if (deleted) {
                JsonResponse response = new JsonResponse(true, "Order deleted successfully", null);
                resp.getWriter().write(gson.toJson(response));
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                JsonResponse response = new JsonResponse(false, "Order not found with ID: " + orderId);
                resp.getWriter().write(gson.toJson(response));
            }
            
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            JsonResponse response = new JsonResponse(false, "Invalid order ID format");
            resp.getWriter().write(gson.toJson(response));
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            JsonResponse response = new JsonResponse(false, "Database error: " + e.getMessage());
            resp.getWriter().write(gson.toJson(response));
        }
    }


    private List<Order> getAllOrders() throws SQLException {
        List<Order> orders = new ArrayList<>();
        String sql = "SELECT * FROM orders ORDER BY order_date DESC";
        
        try (Connection conn = DatabaseUtil.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                Order order = extractOrderFromResultSet(rs);
                // Load order items
                order.setOrderItems(getOrderItemsByOrderId(conn, order.getOrderId()));
                orders.add(order);
            }
        }
        
        return orders;
    }

 
    private Order getOrderById(int orderId) throws SQLException {
        String sql = "SELECT * FROM orders WHERE order_id = ?";
        
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, orderId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Order order = extractOrderFromResultSet(rs);
                    // Load order items
                    order.setOrderItems(getOrderItemsByOrderId(conn, orderId));
                    return order;
                }
            }
        }
        
        return null;
    }

  

    private int createOrder(Order order) throws SQLException {
        Connection conn = null;
        try {
            conn = DatabaseUtil.getConnection();
            conn.setAutoCommit(false);
            
          
            double totalAmount = 0.0;
            if (order.getOrderItems() != null) {
                for (OrderItem item : order.getOrderItems()) {
                    double subtotal = item.getQuantity() * item.getPrice();
                    item.setSubtotal(subtotal);
                    totalAmount += subtotal;
                }
            }
            order.setTotalAmount(totalAmount);
            
           
            if (order.getStatus() == null || order.getStatus().trim().isEmpty()) {
                order.setStatus("PENDING");
            }
            
         
            String sql = "INSERT INTO orders (customer_name, order_date, total_amount, status) VALUES (?, NOW(), ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, order.getCustomerName());
            stmt.setDouble(2, totalAmount);
            stmt.setString(3, order.getStatus());
            stmt.executeUpdate();
            
           
            int orderId = 0;
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    orderId = rs.getInt(1);
                }
            }
            
            
            if (order.getOrderItems() != null && !order.getOrderItems().isEmpty()) {
                String itemSql = "INSERT INTO order_items (order_id, product_name, quantity, price, subtotal) VALUES (?, ?, ?, ?, ?)";
                PreparedStatement itemStmt = conn.prepareStatement(itemSql, Statement.RETURN_GENERATED_KEYS);
                
                for (OrderItem item : order.getOrderItems()) {
                    itemStmt.setInt(1, orderId);
                    itemStmt.setString(2, item.getProductName());
                    itemStmt.setInt(3, item.getQuantity());
                    itemStmt.setDouble(4, item.getPrice());
                    itemStmt.setDouble(5, item.getSubtotal());
                    itemStmt.executeUpdate();
                    
                  
                    try (ResultSet rs = itemStmt.getGeneratedKeys()) {
                        if (rs.next()) {
                            item.setItemId(rs.getInt(1));
                        }
                    }
                }
            }
            
            conn.commit();
            return orderId;
            
        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    
    private boolean updateOrder(Order order) throws SQLException {
        String sql = "UPDATE orders SET customer_name = ?, total_amount = ?, status = ? WHERE order_id = ?";
        
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, order.getCustomerName());
            stmt.setDouble(2, order.getTotalAmount());
            stmt.setString(3, order.getStatus());
            stmt.setInt(4, order.getOrderId());
            
            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        }
    }

    
    private boolean deleteOrder(int orderId) throws SQLException {
        String sql = "DELETE FROM orders WHERE order_id = ?";
        
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, orderId);
            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        }
    }

  
    private Order extractOrderFromResultSet(ResultSet rs) throws SQLException {
        Order order = new Order();
        order.setOrderId(rs.getInt("order_id"));
        order.setCustomerName(rs.getString("customer_name"));
        order.setOrderDate(rs.getTimestamp("order_date"));
        order.setTotalAmount(rs.getDouble("total_amount"));
        order.setStatus(rs.getString("status"));
        order.setCreatedAt(rs.getTimestamp("created_at"));
        order.setUpdatedAt(rs.getTimestamp("updated_at"));
        return order;
    }


    private OrderItem extractOrderItemFromResultSet(ResultSet rs) throws SQLException {
        OrderItem item = new OrderItem();
        item.setItemId(rs.getInt("item_id"));
        item.setOrderId(rs.getInt("order_id"));
        item.setProductName(rs.getString("product_name"));
        item.setQuantity(rs.getInt("quantity"));
        item.setPrice(rs.getDouble("price"));
        item.setSubtotal(rs.getDouble("subtotal"));
        item.setCreatedAt(rs.getTimestamp("created_at"));
        item.setUpdatedAt(rs.getTimestamp("updated_at"));
        return item;
    }
}
