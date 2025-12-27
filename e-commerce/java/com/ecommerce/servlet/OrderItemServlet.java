package com.ecommerce.servlet;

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

public class OrderItemServlet extends HttpServlet {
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
                
                List<OrderItem> items = getAllOrderItems();
                JsonResponse response = new JsonResponse(true, "Order items retrieved successfully", items);
                resp.getWriter().write(gson.toJson(response));
            } else {
                
                String[] pathParts = pathInfo.split("/");
                int itemId = Integer.parseInt(pathParts[1]);
                OrderItem item = getOrderItemById(itemId);
                
                if (item != null) {
                    JsonResponse response = new JsonResponse(true, "Order item retrieved successfully", item);
                    resp.getWriter().write(gson.toJson(response));
                } else {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    JsonResponse response = new JsonResponse(false, "Order item not found with ID: " + itemId);
                    resp.getWriter().write(gson.toJson(response));
                }
            }
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            JsonResponse response = new JsonResponse(false, "Invalid item ID format");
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
            OrderItem item = gson.fromJson(reader, OrderItem.class);
            
           
            if (item.getOrderId() <= 0) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                JsonResponse response = new JsonResponse(false, "Valid order ID is required");
                resp.getWriter().write(gson.toJson(response));
                return;
            }
            
            if (item.getProductName() == null || item.getProductName().trim().isEmpty()) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                JsonResponse response = new JsonResponse(false, "Product name is required");
                resp.getWriter().write(gson.toJson(response));
                return;
            }
            
            if (item.getQuantity() <= 0) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                JsonResponse response = new JsonResponse(false, "Quantity must be greater than 0");
                resp.getWriter().write(gson.toJson(response));
                return;
            }

            int itemId = createOrderItem(item);
            item.setItemId(itemId);
            
            resp.setStatus(HttpServletResponse.SC_CREATED);
            JsonResponse response = new JsonResponse(true, "Order item added successfully", item);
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
            JsonResponse response = new JsonResponse(false, "Item ID is required");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

       
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.equals("/")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            JsonResponse response = new JsonResponse(false, "Item ID is required");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

        try {
            String[] pathParts = pathInfo.split("/");
            int itemId = Integer.parseInt(pathParts[1]);
            
            boolean deleted = deleteOrderItem(itemId);
            
            if (deleted) {
                JsonResponse response = new JsonResponse(true, "Order item deleted successfully", null);
                resp.getWriter().write(gson.toJson(response));
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                JsonResponse response = new JsonResponse(false, "Order item not found with ID: " + itemId);
                resp.getWriter().write(gson.toJson(response));
            }
            
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            JsonResponse response = new JsonResponse(false, "Invalid item ID format");
            resp.getWriter().write(gson.toJson(response));
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            JsonResponse response = new JsonResponse(false, "Database error: " + e.getMessage());
            resp.getWriter().write(gson.toJson(response));
        }
    }

   
    private List<OrderItem> getAllOrderItems() throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        String sql = "SELECT * FROM order_items ORDER BY order_id, item_id";
        
        try (Connection conn = DatabaseUtil.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                OrderItem item = extractOrderItemFromResultSet(rs);
                items.add(item);
            }
        }
        
        return items;
    }



    private OrderItem getOrderItemById(int itemId) throws SQLException {
        String sql = "SELECT * FROM order_items WHERE item_id = ?";
        
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, itemId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return extractOrderItemFromResultSet(rs);
                }
            }
        }
        
        return null;
    }

   
    private int createOrderItem(OrderItem item) throws SQLException {
   
        double subtotal = item.getQuantity() * item.getPrice();
        item.setSubtotal(subtotal);
        
        Connection conn = null;
        try {
            conn = DatabaseUtil.getConnection();
            conn.setAutoCommit(false);
            
      
            String sql = "INSERT INTO order_items (order_id, product_name, quantity, price, subtotal) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setInt(1, item.getOrderId());
            stmt.setString(2, item.getProductName());
            stmt.setInt(3, item.getQuantity());
            stmt.setDouble(4, item.getPrice());
            stmt.setDouble(5, subtotal);
            stmt.executeUpdate();
            
           
            int itemId = 0;
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    itemId = rs.getInt(1);
                }
            }
            
            String updateOrderSql = "UPDATE orders SET total_amount = (SELECT SUM(subtotal) FROM order_items WHERE order_id = ?) WHERE order_id = ?";
            PreparedStatement updateStmt = conn.prepareStatement(updateOrderSql);
            updateStmt.setInt(1, item.getOrderId());
            updateStmt.setInt(2, item.getOrderId());
            updateStmt.executeUpdate();
            
            conn.commit();
            return itemId;
            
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

 
    private boolean updateOrderItem(OrderItem item) throws SQLException {
      
        double subtotal = item.getQuantity() * item.getPrice();
        item.setSubtotal(subtotal);
        
        Connection conn = null;
        try {
            conn = DatabaseUtil.getConnection();
            conn.setAutoCommit(false);
            
     
            String sql = "UPDATE order_items SET product_name = ?, quantity = ?, price = ?, subtotal = ? WHERE item_id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, item.getProductName());
            stmt.setInt(2, item.getQuantity());
            stmt.setDouble(3, item.getPrice());
            stmt.setDouble(4, subtotal);
            stmt.setInt(5, item.getItemId());
            
           
    }

    
    private boolean deleteOrderItem(int itemId) throws SQLException {
        Connection conn = null;
        try {
            conn = DatabaseUtil.getConnection();
            conn.setAutoCommit(false);
            
           
            String getOrderIdSql = "SELECT order_id FROM order_items WHERE item_id = ?";
            PreparedStatement getStmt = conn.prepareStatement(getOrderIdSql);
            getStmt.setInt(1, itemId);
            ResultSet rs = getStmt.executeQuery();
            
            int orderId = 0;
            if (rs.next()) {
                orderId = rs.getInt("order_id");
            } else {
                return false;
            }
            
           
            String sql = "DELETE FROM order_items WHERE item_id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, itemId);
            int rowsAffected = stmt.executeUpdate();
            
            if (rowsAffected > 0) {
               
                String updateOrderSql = "UPDATE orders SET total_amount = COALESCE((SELECT SUM(subtotal) FROM order_items WHERE order_id = ?), 0) WHERE order_id = ?";
                PreparedStatement updateStmt = conn.prepareStatement(updateOrderSql);
                updateStmt.setInt(1, orderId);
                updateStmt.setInt(2, orderId);
                updateStmt.executeUpdate();
            }
            
            conn.commit();
            return rowsAffected > 0;
            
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

   
    
}
