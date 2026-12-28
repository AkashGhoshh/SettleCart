package com.java.settlecart.entity;

/**
 * Fixed RBAC roles — always store as EnumType.STRING (never ORDINAL) in
 * PostgreSQL.
 */
public enum Role {
    CUSTOMER,
    VENDOR,
    ADMIN,
    SUPER_ADMIN
}