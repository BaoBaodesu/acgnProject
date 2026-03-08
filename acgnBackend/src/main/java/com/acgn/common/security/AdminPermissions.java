package com.acgn.common.security;

public final class AdminPermissions {

    private AdminPermissions() {}

    public static final String CONTENT_READ = "PERM_CONTENT_READ";
    public static final String CONTENT_WRITE = "PERM_CONTENT_WRITE";
    public static final String CONTENT_DELETE = "PERM_CONTENT_DELETE";

    public static final String USER_READ = "PERM_USER_READ";
    public static final String USER_WRITE = "PERM_USER_WRITE";
    public static final String ADMIN_GRANT = "PERM_ADMIN_GRANT";

    public static final String SYSTEM_CONFIG_INIT = "PERM_SYSTEM_CONFIG_INIT";
    public static final String SYSTEM_CONFIG_PUBLISH = "PERM_SYSTEM_CONFIG_PUBLISH";
    public static final String SYSTEM_CONFIG_ROLLBACK = "PERM_SYSTEM_CONFIG_ROLLBACK";
    public static final String SYSTEM_CACHE_REFRESH = "PERM_SYSTEM_CACHE_REFRESH";
    public static final String SYSTEM_CACHE_REFRESH_ALL = "PERM_SYSTEM_CACHE_REFRESH_ALL";

    public static final String NOTIFY_PUBLISH = "PERM_NOTIFY_PUBLISH";
}
