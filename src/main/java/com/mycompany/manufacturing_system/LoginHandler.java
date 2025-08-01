package com.mycompany.manufacturing_system;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/**
 * Login handler modified to use plain text passwords
 */
public class LoginHandler {
    private Connection connection;
    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final int LOCKOUT_DURATION_MINUTES = 30;
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$"
    );

    public LoginHandler() throws SQLException {
        connection = DatabaseConnection.getConnection();
    }

    /**
     * Authenticate user with plain text password
     */
    public User authenticate(String username, String password) {
        // Input validation
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            logSecurityEvent(username, "LOGIN_ATTEMPT", false, "Empty credentials");
            return null;
        }
        
        // Sanitize input
        username = sanitizeInput(username);
        
        // Check if account is locked
        if (isAccountLocked(username)) {
            logSecurityEvent(username, "LOGIN_BLOCKED", false, "Account locked due to multiple failed attempts");
            return null;
        }
        
        String query = "SELECT u.user_id, u.username, u.password, r.role_name, u.full_name, u.email, u.department, u.is_active " +
                       "FROM users u JOIN roles r ON u.role_id = r.role_id " +
                       "WHERE u.username = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, username);
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                String storedPassword = rs.getString("password");
                
                // Verify password (plain text comparison)
                if (password.equals(storedPassword)) {
                    // Successful login
                    User user = createUserFromResultSet(rs);
                    
                    // Reset failed attempts and update last login
                    resetFailedAttempts(username);
                    updateLastLogin(username);
                    
                    // Log successful login
                    logSecurityEvent(username, "LOGIN_SUCCESS", true, "User logged in successfully");
                    logUserActivity(user.getUserId(), "LOGIN", "User logged in successfully");
                    
                    return user;
                } else {
                    // Failed login - increment failed attempts
                    incrementFailedAttempts(username);
                    logSecurityEvent(username, "LOGIN_FAILED", false, "Invalid password");
                }
            } else {
                logSecurityEvent(username, "LOGIN_FAILED", false, "Username not found");
            }
        } catch (SQLException e) {
            System.err.println("Authentication error: " + e.getMessage());
            System.err.println("SQL State: " + e.getSQLState());
            System.err.println("Error Code: " + e.getErrorCode());
            e.printStackTrace();
            logSecurityEvent(username, "LOGIN_ERROR", false, "Database error during authentication: " + e.getMessage());
        }
        return null;
    }

    /**
     * Register new user with plain text password
     */
    public boolean registerUser(User user) {
        if (!isValidRegistrationData(user)) {
            return false;
        }
        
        String query = """
            INSERT INTO users (username, password, role_id, full_name, email, department, employee_id, hire_date, is_active, created_at, updated_at)
            VALUES (?, ?, (SELECT role_id FROM roles WHERE role_name = ?), ?, ?, ?, ?, CURDATE(), 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """;
        
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, user.getUsername());
            stmt.setString(2, user.getPassword()); // Store password as plain text
            stmt.setString(3, user.getRole());
            stmt.setString(4, user.getFullName());
            stmt.setString(5, user.getEmail().isEmpty() ? null : user.getEmail());
            stmt.setString(6, user.getDepartment());
            stmt.setString(7, generateEmployeeId());
            int rowsAffected = stmt.executeUpdate();
            
            logSecurityEvent(user.getUsername(), "REGISTER_SUCCESS", true, "New user registered: " + user.getUsername());
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("Registration error: " + e.getMessage());
            logSecurityEvent(user.getUsername(), "REGISTER_FAILED", false, "Registration error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Check if username already exists
     */
    public boolean usernameExists(String username) {
        String query = "SELECT COUNT(*) FROM users WHERE username = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.err.println("Error checking username: " + e.getMessage());
        }
        return false;
    }

    /**
     * Create User object from ResultSet
     */
    private User createUserFromResultSet(ResultSet rs) throws SQLException {
        String role = rs.getString("role_name");
        User user = new User(rs.getString("username"), "", role);
        user.setUserId(rs.getInt("user_id"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setDepartment(rs.getString("department"));
        user.setActive(rs.getBoolean("is_active"));
        return user;
    }

    /**
     * Check if account is locked
     */
    private boolean isAccountLocked(String username) {
        String query = "SELECT account_locked_until, failed_login_attempts FROM users WHERE username = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                Timestamp lockedUntil = rs.getTimestamp("account_locked_until");
                int failedAttempts = rs.getInt("failed_login_attempts");
                
                if (failedAttempts >= MAX_LOGIN_ATTEMPTS && lockedUntil != null) {
                    LocalDateTime lockTime = lockedUntil.toLocalDateTime();
                    LocalDateTime now = LocalDateTime.now();
                    
                    if (lockTime.isAfter(now)) {
                        return true;
                    } else {
                        resetFailedAttempts(username);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error checking account lock status: " + e.getMessage());
        }
        return false;
    }

    /**
     * Reset failed login attempts
     */
    private void resetFailedAttempts(String username) {
        String query = "UPDATE users SET failed_login_attempts = 0, account_locked_until = NULL WHERE username = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, username);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error resetting failed attempts: " + e.getMessage());
        }
    }

    /**
     * Update last login timestamp
     */
    private void updateLastLogin(String username) {
        String query = "UPDATE users SET last_login = CURRENT_TIMESTAMP, login_attempts = login_attempts + 1 WHERE username = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, username);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating last login: " + e.getMessage());
        }
    }

    /**
     * Increment failed login attempts
     */
    private void incrementFailedAttempts(String username) {
        String query = """
            UPDATE users 
            SET failed_login_attempts = failed_login_attempts + 1,
                account_locked_until = CASE 
                    WHEN failed_login_attempts + 1 >= ? THEN ? 
                    ELSE account_locked_until 
                END
            WHERE username = ?
            """;
        
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            LocalDateTime lockoutTime = LocalDateTime.now().plusMinutes(LOCKOUT_DURATION_MINUTES);
            stmt.setInt(1, MAX_LOGIN_ATTEMPTS);
            stmt.setTimestamp(2, Timestamp.valueOf(lockoutTime));
            stmt.setString(3, username);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error incrementing failed attempts: " + e.getMessage());
        }
    }

    /**
     * Security event logging for audit trail
     */
    private void logSecurityEvent(String username, String event, boolean success, String details) {
        String insertLog = """
            INSERT INTO audit_log (username, action, status, description, table_name, new_values, timestamp) 
            VALUES (?, ?, ?, ?, 'users', JSON_OBJECT('success', ?, 'details', ?), CURRENT_TIMESTAMP)
            """;
        
        try (PreparedStatement stmt = connection.prepareStatement(insertLog)) {
            stmt.setString(1, username != null ? username : "unknown");
            stmt.setString(2, event);
            stmt.setString(3, success ? "SUCCESS" : "FAILED");
            stmt.setString(4, details);
            stmt.setBoolean(5, success);
            stmt.setString(6, details);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Security logging error: " + e.getMessage());
        }
    }

    /**
     * Enhanced user activity logging
     */
    private void logUserActivity(int userId, String activity, String description) {
        String insertLog = """
            INSERT INTO user_activity_log (user_id, activity, description, ip_address, user_agent, session_id, timestamp) 
            VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
            """;
        
        try (PreparedStatement stmt = connection.prepareStatement(insertLog)) {
            stmt.setInt(1, userId);
            stmt.setString(2, activity);
            stmt.setString(3, description);
            stmt.setString(4, getClientIp());
            stmt.setString(5, getUserAgent());
            stmt.setString(6, generateSessionId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Activity logging error: " + e.getMessage());
        }
    }

    /**
     * Get client IP (placeholder)
     */
    private String getClientIp() {
        return "127.0.0.1";
    }

    /**
     * Get user agent (placeholder)
     */
    private String getUserAgent() {
        return "Mozilla/5.0";
    }

    /**
     * Generate session ID
     */
    private String generateSessionId() {
        return java.util.UUID.randomUUID().toString();
    }

    /**
     * Generate employee ID (placeholder)
     */
    private String generateEmployeeId() {
        return "EMP" + System.currentTimeMillis();
    }

    /**
     * Sanitize input to prevent SQL injection
     */
    private String sanitizeInput(String input) {
        if (input == null) return null;
        return input.replaceAll("[^a-zA-Z0-9@._-]", "");
    }

    /**
     * Validate registration data
     */
    public boolean isValidRegistrationData(User user) {
        if (user == null || user.getUsername() == null || user.getPassword() == null || user.getRole() == null) {
            return false;
        }
        
        if (!EMAIL_PATTERN.matcher(user.getEmail()).matches() && !user.getEmail().isEmpty()) {
            return false;
        }
        
        if (!user.getRole().equals("ADMIN") && !user.getRole().equals("USER") && 
            !user.getRole().equals("SUPERVISOR") && !user.getRole().equals("OPERATOR")) {
            return false;
        }
        
        return user.getUsername().length() >= 4 && user.getPassword().length() >= 8;
    }
} 