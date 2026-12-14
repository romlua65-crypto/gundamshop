package com.devhobby.selenium.core;

import com.devhobby.selenium.config.Config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;

public final class DbCleaner {

    private DbCleaner() {
    }

    public static void deleteAccountsLike(String pattern) {
        if (!enabled()) {
            return;
        }
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM Accounts WHERE Username LIKE ?")) {
            statement.setString(1, pattern);
            statement.executeUpdate();
        } catch (Exception e) {
            throw new IllegalStateException("Không dọn được tài khoản test: " + pattern, e);
        }
    }

    public static void resetSeedProducts() {
        if (!enabled()) {
            return;
        }
        try (Connection connection = connect()) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(
                        "DELETE FROM InvoiceDetails WHERE ProductId IN " +
                        "(SELECT Id FROM Products WHERE Name LIKE 'UI Test%')");
                statement.executeUpdate("DELETE FROM Products WHERE Name LIKE 'UI Test%'");
            }
            upsertProduct(connection, 4, "HGIBO 1/144 Gundam Barbatos Lupus",
                    "/images/hg-barbatos-lupus.jpg", 420000, 25,
                    "High Grade Iron-Blooded Orphans kèm kiếm Mace.", "BANDAI");
            upsertProduct(connection, 5, "Tamiya Basic File Set & Nipper",
                    "/images/logo.png", 550000, 30,
                    "Bộ dụng cụ cắt và mài ba via hỗ trợ lắp ráp sạch sẽ.", "TOOLS");
            upsertProduct(connection, 7, "MG 1/100 Strike Freedom Gundam",
                    "/images/LOGO.jpg", 1380000, 12,
                    "Master Grade tỉ lệ 1/100 với hệ thống cánh Super DRAGOON.", "BANDAI");
        } catch (Exception e) {
            throw new IllegalStateException("Không khôi phục được sản phẩm mẫu", e);
        }
    }

    private static void upsertProduct(Connection connection, int id, String name, String image,
                                      double price, int stock, String description, String categoryId)
            throws Exception {
        String update = "UPDATE Products SET Name=?, Image=?, Price=?, StockQuantity=?, " +
                "Description=?, Active=1, CategoryId=? WHERE Id=?";
        try (PreparedStatement statement = connection.prepareStatement(update)) {
            statement.setString(1, name);
            statement.setString(2, image);
            statement.setDouble(3, price);
            statement.setInt(4, stock);
            statement.setString(5, description);
            statement.setString(6, categoryId);
            statement.setInt(7, id);
            if (statement.executeUpdate() > 0) {
                return;
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET IDENTITY_INSERT Products ON");
        }
        String insert = "INSERT INTO Products (Id, Name, Image, Price, StockQuantity, " +
                "Description, Active, CategoryId) VALUES (?, ?, ?, ?, ?, ?, 1, ?)";
        try (PreparedStatement statement = connection.prepareStatement(insert)) {
            statement.setInt(1, id);
            statement.setString(2, name);
            statement.setString(3, image);
            statement.setDouble(4, price);
            statement.setInt(5, stock);
            statement.setString(6, description);
            statement.setString(7, categoryId);
            statement.executeUpdate();
        } finally {
            try (Statement statement = connection.createStatement()) {
                statement.execute("SET IDENTITY_INSERT Products OFF");
            }
        }
    }

    private static boolean enabled() {
        return Config.getBoolean("db.cleanup", true);
    }

    private static Connection connect() throws Exception {
        return DriverManager.getConnection(
                Config.get("db.url", ""),
                Config.get("db.user", "sa"),
                Config.get("db.password", "123"));
    }
}
